package com.mvtube.car.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class VietnameseVoiceParserTest {

    @Test
    fun `parses mo ve tup play music command`() {
        val cmd = VietnameseVoiceParser.parse("Mở mờ vê túp để phát nhạc Bolero")
        assertEquals(VoiceCommand.Play("nhạc bolero"), cmd)
    }

    @Test
    fun `parses em vi tup search command`() {
        val cmd = VietnameseVoiceParser.parse("Em vi túp tìm nhạc Sơn Tùng")
        assertEquals(VoiceCommand.Search("nhạc sơn tùng"), cmd)
    }

    @Test
    fun `parses direct song name as play`() {
        val cmd = VietnameseVoiceParser.parse("Cắt đôi nỗi sầu")
        assertEquals(VoiceCommand.Play("cắt đôi nỗi sầu"), cmd)
    }

    @Test
    fun `parses transport and background commands`() {
        assertEquals(VoiceCommand.Next, VietnameseVoiceParser.parse("Em vi túp qua bài"))
        assertEquals(VoiceCommand.Pause, VietnameseVoiceParser.parse("Tạm dừng nhạc"))
        assertEquals(VoiceCommand.HideToBackground, VietnameseVoiceParser.parse("Mờ vê túp ẩn màn hình"))
        assertEquals(VoiceCommand.SetAudioOnly(true), VietnameseVoiceParser.parse("Chỉ nghe nhạc thôi"))
    }

    @Test
    fun `does not confuse song titles containing control keywords`() {
        assertEquals(VoiceCommand.Play("nhạc coldplay"), VietnameseVoiceParser.parse("Phát nhạc Coldplay"))
        assertEquals(VoiceCommand.Play("next level"), VietnameseVoiceParser.parse("Mở Next Level"))
        assertEquals(VoiceCommand.Play("đừng dừng lại"), VietnameseVoiceParser.parse("Mở bài Đừng dừng lại"))
        assertEquals(VoiceCommand.Search("tiếp tục yêu em"), VietnameseVoiceParser.parse("Tìm bài Tiếp tục yêu em"))
    }
}
