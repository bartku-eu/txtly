package com.txtly.app.data.model

data class FileNode(
    val uri: String,
    val name: String,
    val isDirectory: Boolean,
    val mimeType: String? = null,
    val size: Long = 0L,
    val lastModified: Long = 0L
)

data class RecentFile(
    val uri: String,
    val name: String,
    val isDirectory: Boolean,
    val lastOpened: Long = System.currentTimeMillis()
)
