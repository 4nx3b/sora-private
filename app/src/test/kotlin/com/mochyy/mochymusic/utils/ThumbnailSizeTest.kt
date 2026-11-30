package com.mochyy.mochymusic.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ThumbnailSizeTest {

    @Test
    fun bucketsRoundUp() {
        assertEquals(64, thumbnailBucket(1))
        assertEquals(64, thumbnailBucket(64))
        assertEquals(128, thumbnailBucket(65))
        assertEquals(256, thumbnailBucket(200))
        assertEquals(512, thumbnailBucket(512))
        assertEquals(1024, thumbnailBucket(900))
        assertEquals(1024, thumbnailBucket(4000))
    }

    @Test
    fun memoryKeysDifferPerBucketWhileDiskKeysMatch() {
        val url = "https://i.ytimg.com/vi/6KjVYeQ9SRw/hqdefault.jpg?sqp=abc&rs=def"
        assertNotEquals(thumbnailMemoryKey(url, 64), thumbnailMemoryKey(url, 512))
        assertEquals(thumbnailMemoryKey(url, 60), thumbnailMemoryKey(url, 64))
        assertEquals(stableImageKey(url), stableImageKey("https://i.ytimg.com/vi/6KjVYeQ9SRw/hqdefault.jpg?sqp=xyz"))
    }
}
