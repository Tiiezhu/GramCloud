package com.drdisagree.teledrive.domain.repository

data class CacheStats(
    val thumbnailBytes: Long,
    val previewBytes: Long,
    val streamBytes: Long,
    val tempBytes: Long,
    val tdlibBytes: Long
) {
    val appCacheBytes: Long
        get() = previewBytes + streamBytes + tempBytes + tdlibBytes

    val totalBytes: Long
        get() = thumbnailBytes + appCacheBytes
}
