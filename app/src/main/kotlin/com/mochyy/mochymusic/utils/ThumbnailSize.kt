package com.mochyy.mochymusic.utils

private val ThumbnailBuckets = intArrayOf(64, 128, 256, 512, 1024)

fun thumbnailBucket(px: Int): Int = ThumbnailBuckets.firstOrNull { px <= it } ?: ThumbnailBuckets.last()

fun thumbnailMemoryKey(url: String, px: Int): String = stableImageKey(url) + "@" + thumbnailBucket(px)
