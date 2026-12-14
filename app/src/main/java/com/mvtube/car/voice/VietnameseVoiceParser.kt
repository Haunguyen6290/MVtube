package com.mvtube.car.voice

sealed interface VoiceCommand {
    data class Play(val query: String) : VoiceCommand
    data class Search(val query: String) : VoiceCommand
    data object Next : VoiceCommand
    data object Previous : VoiceCommand
    data object Pause : VoiceCommand
    data object Resume : VoiceCommand
    data object HideToBackground : VoiceCommand
    data class SetAudioOnly(val enabled: Boolean) : VoiceCommand
    data object OpenAppOnly : VoiceCommand
}

object VietnameseVoiceParser {

    // Các cách đọc / nhận dạng phổ biến của tên app MVtube trong tiếng Việt
    private val appNameAliases = listOf(
        "mở ứng dụng mờ vê túp",
        "mở ứng dụng em vi túp",
        "mở ứng dụng mvtube",
        "mở ứng dụng mv tube",
        "mở app mờ vê túp",
        "mở app em vi túp",
        "mở app mvtube",
        "mở app mv tube",
        "mở mờ vê túp",
        "mở em vi túp",
        "mở mê vê túp",
        "mở mv túp",
        "mở mv tube",
        "mở mvtube",
        "trên mờ vê túp",
        "trên em vi túp",
        "trên mv túp",
        "trên mv tube",
        "trên mvtube",
        "bằng mờ vê túp",
        "bằng em vi túp",
        "bằng mvtube",
        "mờ vê túp ơi",
        "em vi túp ơi",
        "mvtube ơi",
        "mờ vê túp",
        "mờ vờ túp",
        "mờ vê tu",
        "em vi túp",
        "em vi tu",
        "em bi túp",
        "mê vê túp",
        "mv túp",
        "mv tube",
        "mvtube",
        "m v tube"
    )

    private val connectorPrefixes = listOf(
        "để ", "giúp tôi ", "giùm tôi ", "hộ tôi ", "cho tôi ", "đi ", "nhé ", "nha "
    )

    private val searchPrefixes = listOf(
        "tìm kiếm bài hát ", "tìm kiếm nhạc ", "tìm kiếm video ", "tìm kiếm ",
        "tìm bài hát ", "tìm bài ", "tìm nhạc ", "tìm video ", "tìm "
    )

    private val playPrefixes = listOf(
        "phát bài hát ", "phát bài ", "phát video ", "phát ",
        "mở bài hát ", "mở bài ", "mở video ", "mở ",
        "bật bài hát ", "bật bài ", "bật video ", "bật ",
        "nghe bài hát ", "nghe bài ", "nghe ",
        "chơi bài ", "chơi nhạc ", "chơi "
    )

    fun parse(rawInput: String): VoiceCommand {
        val cleaned = normalizeAndStripAppName(rawInput)
        if (cleaned.isBlank()) {
            return VoiceCommand.OpenAppOnly
        }

        // Kiểm tra lệnh tìm kiếm tường minh trước (tránh khớp nhầm tên bài hát chứa "play"/"next"/"dừng lại")
        for (prefix in searchPrefixes) {
            if (cleaned.startsWith(prefix)) {
                val query = cleaned.removePrefix(prefix).trim()
                val finalQuery = if (prefix.contains("nhạc") && !query.contains("nhạc")) {
                    "nhạc $query"
                } else {
                    query
                }
                if (finalQuery.isNotBlank()) {
                    return VoiceCommand.Search(finalQuery)
                }
            }
        }

        // Lệnh điều khiển trực tiếp (chỉ khớp đúng cụm lệnh, không khớp nhầm tên bài dài)
        when {
            matchesCommand(cleaned, listOf("bài tiếp theo", "qua bài", "chuyển bài", "bài kế tiếp", "tiếp theo", "next")) ->
                return VoiceCommand.Next

            matchesCommand(cleaned, listOf("bài trước", "quay lại bài trước", "lùi bài", "bài cũ", "previous")) ->
                return VoiceCommand.Previous

            matchesCommand(cleaned, listOf("tạm dừng", "tạm dừng nhạc", "dừng lại", "dừng nhạc", "tắt nhạc", "ngừng phát", "pause")) ->
                return VoiceCommand.Pause

            matchesCommand(cleaned, listOf("phát tiếp", "tiếp tục", "mở lại nhạc", "chơi tiếp", "play", "resume")) ->
                return VoiceCommand.Resume

            matchesCommand(cleaned, listOf("ẩn màn hình", "ẩn ứng dụng", "chạy nền", "thu nhỏ", "về màn hình chính")) ->
                return VoiceCommand.HideToBackground

            matchesCommand(cleaned, listOf("chỉ nghe nhạc", "chế độ nghe nhạc", "tắt hình", "tiết kiệm 4g")) ->
                return VoiceCommand.SetAudioOnly(true)

            matchesCommand(cleaned, listOf("bật hình", "xem video", "mở hình", "hiện video")) ->
                return VoiceCommand.SetAudioOnly(false)
        }

        // Lệnh phát trực tiếp bài đầu tiên
        for (prefix in playPrefixes) {
            if (cleaned.startsWith(prefix)) {
                val query = cleaned.removePrefix(prefix).trim()
                if (query.isNotBlank()) {
                    return VoiceCommand.Play(query)
                }
            }
        }

        // Mặc định trên ô tô: nói thẳng tên bài/ca sĩ -> phát luôn để tài xế không phải bấm thêm
        return VoiceCommand.Play(cleaned)
    }

    internal fun normalizeAndStripAppName(rawInput: String): String {
        var text = rawInput
            .lowercase()
            .replace(Regex("[,.;:!?\"']"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        // Lọc các cụm tên app ở đầu, giữa hoặc cuối câu
        for (alias in appNameAliases) {
            text = text.replace(alias, " ")
        }
        text = text.replace(Regex("\\s+"), " ").trim()

        // Lọc các từ nối thừa ở đầu câu ("để phát nhạc..." -> "phát nhạc...")
        var changed = true
        while (changed) {
            changed = false
            for (prefix in connectorPrefixes) {
                if (text.startsWith(prefix)) {
                    text = text.removePrefix(prefix).trim()
                    changed = true
                }
            }
        }

        return text
    }

    private fun matchesCommand(text: String, keywords: List<String>): Boolean {
        val trimmed = text
            .removeSuffix(" đi")
            .removeSuffix(" nhé")
            .removeSuffix(" nha")
            .removeSuffix(" thôi")
            .trim()
        return keywords.any { kw -> text == kw || trimmed == kw }
    }
}
