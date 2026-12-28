package com.mvtube.car.telemetry

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.mvtube.car.BuildConfig
import com.mvtube.car.MVtubeApp
import com.mvtube.car.data.extractor.OkHttpDownloader
import com.mvtube.car.player.FloatingWindowManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object BoxTelemetryReporter {

    private const val TAG = "BoxTelemetry"
    private const val PREFS_NAME = "mvtube_access_prefs"
    private const val KEY_SUSPENDED = "is_box_suspended"
    private const val KEY_FIRST_LOCATION = "first_location_json"
    private const val IP_GEO_URL = "https://ipwho.is/?fields=success,city,region,country_code,latitude,longitude"
    private const val IP_GEO_TTL_MS = 60 * 60 * 1000L
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val geoClient by lazy {
        OkHttpDownloader.sharedOkHttpClient.newBuilder()
            .connectTimeout(3, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(3, java.util.concurrent.TimeUnit.SECONDS)
            .callTimeout(3, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var cachedIpLocation: JSONObject? = null

    @Volatile
    private var cachedIpLocationAtMs: Long = 0L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isSuspended = MutableStateFlow(false)
    val isSuspended: StateFlow<Boolean> = _isSuspended.asStateFlow()

    private val _isCheckingAccess = MutableStateFlow(false)
    val isCheckingAccess: StateFlow<Boolean> = _isCheckingAccess.asStateFlow()

    private val _accessCheckError = MutableStateFlow<String?>(null)
    val accessCheckError: StateFlow<String?> = _accessCheckError.asStateFlow()

    private var lastReportMillis: Long = 0L

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _isSuspended.value = prefs.getBoolean(KEY_SUSPENDED, false)
    }

    fun reportIfStale(context: Context) {
        val now = System.currentTimeMillis()
        if (_isSuspended.value || now - lastReportMillis >= 10 * 60 * 1000L) {
            reportAsync(context)
        }
    }

    fun reportAsync(context: Context) {
        val apiKey = BuildConfig.SUPABASE_KEY
        if (apiKey.isBlank()) {
            Log.w(TAG, "supabase.key is empty; skipping box telemetry.")
            return
        }
        if (!_isCheckingAccess.compareAndSet(false, true)) return

        val appContext = context.applicationContext
        _accessCheckError.value = null
        scope.launch {
            try {
                val payload = runCatching { buildPayload(appContext) }.getOrNull() ?: return@launch
                val delaysMs = longArrayOf(0L, 2_000L, 4_000L)

                for (attempt in delaysMs.indices) {
                    if (delaysMs[attempt] > 0L) {
                        delay(delaysMs[attempt])
                    }
                    val allowed = sendUpsertAndCheckAccess(payload, apiKey)
                    if (allowed != null) {
                        lastReportMillis = System.currentTimeMillis()
                        _accessCheckError.value = null
                        updateSuspendedState(appContext, suspended = !allowed)
                        Log.i(TAG, "Box telemetry synced (allowed=$allowed).")
                        return@launch
                    }
                }
                _accessCheckError.value = "Không kết nối được máy chủ. Vui lòng kiểm tra mạng."
                Log.w(TAG, "Box telemetry failed after 3 attempts.")
            } finally {
                _isCheckingAccess.value = false
            }
        }
    }

    private suspend fun updateSuspendedState(context: Context, suspended: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SUSPENDED, suspended)
            .apply()
        _isSuspended.value = suspended
        if (suspended) {
            withContext(Dispatchers.Main.immediate) {
                runCatching {
                    FloatingWindowManager.hide()
                    MVtubeApp.instance.playerController.stopForSuspension()
                }
            }
        }
    }

    private fun sendUpsertAndCheckAccess(payload: JSONObject, apiKey: String): Boolean? {
        return runCatching {
            val url = "${BuildConfig.SUPABASE_URL}/rpc/report_mvtube_box"
            val rpcBody = JSONObject().apply {
                put("p_payload", payload)
            }
            val request = Request.Builder()
                .url(url)
                .post(rpcBody.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("apikey", apiKey)
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .build()

            OkHttpDownloader.sharedOkHttpClient.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Log.w(TAG, "RPC report_mvtube_box HTTP ${response.code}: $bodyText")
                    return@runCatching null
                }
                if (bodyText.isNotBlank()) {
                    val json = runCatching { JSONObject(bodyText) }.getOrNull()
                    if (json != null && json.has("allowed")) {
                        return@runCatching json.optBoolean("allowed", true)
                    }
                }
                true
            }
        }.getOrNull()
    }

    @SuppressLint("HardwareIds")
    internal fun buildPayload(context: Context): JSONObject {
        val androidId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ).orEmpty().ifBlank { "unknown_${Build.FINGERPRINT.hashCode()}" }

        val serial = readSerialSafely()
        val ramGb = readRoundedRamGb(context)
        val storageGb = readRoundedStorageGb()
        val cpuName = readCpuName()
        val cpuMaxFreq = readCpuMaxFreq()
        val cpuAbi = Build.SUPPORTED_ABIS.joinToString(", ")
        val cpuCores = Runtime.getRuntime().availableProcessors()

        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val networkOperator = runCatching { telephony?.networkOperatorName }.getOrNull()
            ?.takeIf { it.isNotBlank() }
        val networkCountry = runCatching { telephony?.networkCountryIso }.getOrNull()
            ?.takeIf { it.isNotBlank() }

        val dm = context.resources.displayMetrics
        val screenRes = "${dm.widthPixels}x${dm.heightPixels}"

        val deviceName = readDeviceName(context)
        val bluetoothName = readBluetoothName(context)
        val marketName = readFirstNonBlankProp(
            "ro.product.marketname",
            "ro.product.vendor.marketname",
            "ro.product.odm.marketname"
        )
        val vendorModel = readFirstNonBlankProp(
            "ro.product.vendor.model",
            "ro.product.odm.model"
        )

        val metadata = JSONObject().apply {
            put("build_fingerprint", Build.FINGERPRINT)
            put("build_id", Build.ID)
            put("build_display", Build.DISPLAY)
            put("build_model", Build.MODEL)
            put("build_device", Build.DEVICE)
            put("build_board", Build.BOARD)
            put("build_hardware", Build.HARDWARE)
            put("android_security_patch", Build.VERSION.SECURITY_PATCH)
            put("screen_resolution", screenRes)
            if (!bluetoothName.isNullOrBlank()) put("bluetooth_name", bluetoothName)
            if (!deviceName.isNullOrBlank()) put("device_name", deviceName)
            if (!marketName.isNullOrBlank()) put("market_name", marketName)
            if (!vendorModel.isNullOrBlank()) put("vendor_model", vendorModel)
            put("mvtube_version", BuildConfig.VERSION_NAME)
            put("mvtube_build", BuildConfig.VERSION_CODE)

            val currentLocation = fetchIpLocation()
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedFirstRaw = prefs.getString(KEY_FIRST_LOCATION, null)
            val firstLocation = savedFirstRaw
                ?.let { runCatching { JSONObject(it) }.getOrNull() }
                ?: currentLocation?.also {
                    prefs.edit().putString(KEY_FIRST_LOCATION, it.toString()).apply()
                }

            if (firstLocation != null) put("first_location", firstLocation)
            if (currentLocation != null) put("last_location", currentLocation)
        }

        return JSONObject().apply {
            put("android_id", androidId)
            if (!serial.isNullOrBlank()) put("serial_number", serial)
            put("device_model", Build.MODEL)
            put("device_manufacturer", Build.MANUFACTURER)
            put("android_version", Build.VERSION.RELEASE)
            put("android_sdk_int", Build.VERSION.SDK_INT)
            put("app_version_code", BuildConfig.VERSION_CODE)
            put("app_version_name", "MVtube ${BuildConfig.VERSION_NAME}")
            if (ramGb > 0) put("ram_total_gb", ramGb)
            if (storageGb > 0) put("storage_total_gb", storageGb)
            if (cpuName.isNotBlank()) put("cpu_name", cpuName)
            if (!cpuMaxFreq.isNullOrBlank()) put("cpu_max_freq", cpuMaxFreq)
            if (cpuAbi.isNotBlank()) put("cpu_abi", cpuAbi)
            put("cpu_cores", cpuCores)
            put("build_brand", Build.BRAND)
            put("build_product", Build.PRODUCT)
            put("locale", Locale.getDefault().toString())
            put("timezone", TimeZone.getDefault().id)
            if (networkOperator != null) put("network_operator", networkOperator)
            if (networkCountry != null) put("network_country", networkCountry)
            put("last_seen_at", Instant.now().toString())
            put("metadata", metadata)
        }
    }

    @SuppressLint("MissingPermission", "HardwareIds")
    private fun readSerialSafely(): String? {
        val fromProp = readSystemProperty("ro.serialno")
        if (!fromProp.isNullOrBlank() && !fromProp.equals("unknown", ignoreCase = true)) {
            return fromProp
        }

        return runCatching {
            @Suppress("DEPRECATION")
            val legacy = Build.SERIAL
            legacy.takeIf { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
        }.getOrNull()
    }

    private fun readDeviceName(context: Context): String? {
        return runCatching {
            Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    private fun readBluetoothName(context: Context): String? {
        // 1. Settings.Secure "bluetooth_name" (works on most Qualcomm car boxes without runtime permission)
        val secureBt = runCatching {
            Settings.Secure.getString(context.contentResolver, "bluetooth_name")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
        if (secureBt != null) return secureBt

        // 2. OEM Bluetooth system properties
        val propBt = readFirstNonBlankProp(
            "persist.sys.bt.name",
            "persist.vendor.bt.name",
            "ro.bluetooth.name"
        )
        if (propBt != null) return propBt

        // 3. BluetoothAdapter.name (only if permission already granted or Android < 12)
        val canReadAdapter = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        if (canReadAdapter) {
            val adapterName = runCatching {
                val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                bm?.adapter?.name?.trim()?.takeIf { it.isNotBlank() }
            }.getOrNull()
            if (adapterName != null) return adapterName
        }

        // 4. Fallback to system device_name
        return readDeviceName(context)
    }

    private fun readFirstNonBlankProp(vararg keys: String): String? {
        for (key in keys) {
            val value = readSystemProperty(key)
            if (!value.isNullOrBlank() && !value.equals("unknown", ignoreCase = true)) {
                return value
            }
        }
        return null
    }

    private fun readSystemProperty(key: String): String? {
        return runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val get = clazz.getMethod("get", String::class.java)
            (get.invoke(null, key) as? String)?.trim()
        }.getOrNull()
    }

    private fun readRoundedRamGb(context: Context): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val rawGb = info.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
        val tiers = listOf(1, 2, 3, 4, 6, 8, 12, 16, 32)
        return tiers.minByOrNull { abs(it - rawGb) } ?: rawGb.toInt().coerceAtLeast(1)
    }

    private fun readRoundedStorageGb(): Int {
        return runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val rawGb = stat.totalBytes.toDouble() / (1000.0 * 1000.0 * 1000.0)
            val tiers = listOf(16, 32, 64, 128, 256, 512, 1024)
            tiers.firstOrNull { it >= rawGb * 0.9 } ?: tiers.last()
        }.getOrDefault(0)
    }

    private fun readCpuName(): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val soc = Build.SOC_MODEL
            if (!soc.isNullOrBlank() && !soc.equals("unknown", ignoreCase = true)) {
                val mfg = Build.SOC_MANUFACTURER
                return if (!mfg.isNullOrBlank() && !soc.contains(mfg, ignoreCase = true)) {
                    "$mfg $soc"
                } else {
                    soc
                }
            }
        }
        val fromProc = runCatching {
            File("/proc/cpuinfo").readLines().firstNotNullOfOrNull { line ->
                if (line.startsWith("Hardware", ignoreCase = true) ||
                    line.startsWith("model name", ignoreCase = true)
                ) {
                    line.substringAfter(":").trim().takeIf { it.isNotBlank() }
                } else {
                    null
                }
            }
        }.getOrNull()
        return fromProc ?: Build.HARDWARE
    }

    private fun readCpuMaxFreq(): String? {
        return runCatching {
            var maxKhz = 0L
            val cores = Runtime.getRuntime().availableProcessors().coerceIn(1, 16)
            for (i in 0 until cores) {
                val f = File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq")
                if (f.exists() && f.canRead()) {
                    val khz = f.readText().trim().toLongOrNull() ?: 0L
                    if (khz > maxKhz) maxKhz = khz
                }
            }
            if (maxKhz > 0L) {
                val ghz = maxKhz / 1_000_000.0
                String.format(Locale.US, "%.2f GHz", ghz)
            } else {
                null
            }
        }.getOrNull()
    }

    /**
     * Zero-permission IP geolocation (city/region level) so MVtube never annoys
     * car drivers with a GPS permission dialog while still reporting activation city.
     */
    private fun fetchIpLocation(): JSONObject? {
        val now = System.currentTimeMillis()
        val cached = cachedIpLocation
        if (cached != null && now - cachedIpLocationAtMs < IP_GEO_TTL_MS) {
            return runCatching { JSONObject(cached.toString()) }.getOrNull()
        }

        val fetched = runCatching {
            val request = Request.Builder()
                .url(IP_GEO_URL)
                .header("Accept", "application/json")
                .get()
                .build()

            geoClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@runCatching null
                val json = JSONObject(body)
                if (!json.optBoolean("success", false)) return@runCatching null

                val city = json.optString("city").trim()
                val region = json.optString("region").trim()
                val label = when {
                    city.isNotBlank() && region.isNotBlank() && !city.equals(region, ignoreCase = true) -> "$city, $region"
                    city.isNotBlank() -> city
                    region.isNotBlank() -> region
                    else -> return@runCatching null
                }
                val lat = json.optDouble("latitude", Double.NaN)
                val lng = json.optDouble("longitude", Double.NaN)

                JSONObject().apply {
                    put("label", label)
                    put("city", city.ifBlank { region })
                    put("district", "")
                    if (!lat.isNaN() && !lng.isNaN()) {
                        put("lat", lat)
                        put("lng", lng)
                    }
                    put("source", "ip")
                    put("at", Instant.now().toString())
                }
            }
        }.getOrNull()

        if (fetched != null) {
            cachedIpLocation = fetched
            cachedIpLocationAtMs = now
        }
        return fetched
    }
}
