import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) {
        f.inputStream().use { load(it) }
    }
}
val supabaseKey: String = localProps.getProperty("supabase.key")?.takeIf { it.isNotBlank() }
    ?: System.getenv("SUPABASE_KEY")?.takeIf { it.isNotBlank() }
    ?: ""
val keystorePassword: String = localProps.getProperty("keystore.password")?.takeIf { it.isNotBlank() }
    ?: System.getenv("KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }
    ?: ""
val keystoreAlias: String = localProps.getProperty("keystore.alias")?.takeIf { it.isNotBlank() }
    ?: System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() }
    ?: "mvtube"
val keystoreKeyPassword: String = localProps.getProperty("keystore.keyPassword")?.takeIf { it.isNotBlank() }
    ?: System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() }
    ?: keystorePassword
val hasReleaseKeystore: Boolean = file("keystore/mvtube.jks").exists() && keystorePassword.isNotBlank()

android {
    namespace = "com.mvtube.car"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.mvtube.car"
        minSdk = 28
        targetSdk = 34
        versionCode = 17
        versionName = "1.4.3"

        buildConfigField("String", "SUPABASE_URL", "\"https://kibxnlhgdprkevqnbtfy.supabase.co/rest/v1\"")
        buildConfigField("String", "SUPABASE_KEY", "\"$supabaseKey\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("mvtube") {
            storeFile = file("keystore/mvtube.jks")
            storePassword = keystorePassword
            keyAlias = keystoreAlias
            keyPassword = keystoreKeyPassword
        }
    }

    buildTypes {
        debug {
            if (hasReleaseKeystore) {
                signingConfig = signingConfigs.getByName("mvtube")
            }
        }
        release {
            signingConfig = signingConfigs.getByName("mvtube")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs.nio)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.dash)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.datasource.okhttp)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.okhttp)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)
    implementation(libs.guava)
    implementation(libs.newpipe.extractor)

    testImplementation(libs.junit)
}
