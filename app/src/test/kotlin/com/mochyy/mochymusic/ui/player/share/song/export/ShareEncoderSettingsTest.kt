package com.mochyy.mochymusic.ui.player.share.song.export

import android.media.MediaCodecInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class ShareEncoderSettingsTest {

    @Test
    fun keyframeIntervalFollowsTheRate() {
        assertEquals(2f, shareIFrameIntervalSeconds(30), 0f)
        assertEquals(1f, shareIFrameIntervalSeconds(60), 0f)
        assertEquals(1f, shareIFrameIntervalSeconds(120), 0f)
    }

    @Test
    fun cbrWhenTheEncoderTakesIt() {
        assertEquals(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR, shareBitrateMode(true))
        assertEquals(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR, shareBitrateMode(false))
        assertEquals(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR, shareBitrateMode(true, 2160, 60))
        assertEquals(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR, shareBitrateMode(true, 2160, 120))
        assertEquals(MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR, shareBitrateMode(true, 1080, 120))
    }

    @Test
    fun supportLevels() {
        assertEquals(ShareSupport.Confirmed, shareSupportOf(sizeSupported = true, sizeAndRateSupported = true))
        assertEquals(ShareSupport.Unconfirmed, shareSupportOf(sizeSupported = true, sizeAndRateSupported = false))
        assertEquals(ShareSupport.Impossible, shareSupportOf(sizeSupported = false, sizeAndRateSupported = false))
    }
}
