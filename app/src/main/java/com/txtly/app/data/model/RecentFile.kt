package com.txtly.app.data.model

import java.lang.System

data class RecentFile(
    val uri: String,
    val name: String,
    val isDirectory: Boolean,
    val lastOpened: Long = System.currentTimeMillis(),
    /** null or "local" for on-device files, "github" for GitHub entries. */
    val source: String? = null,
    val repoOwner: String? = null,
    val repoName: String? = null,
    val branch: String? = null,
    val repoPath: String? = null
) {
    val isGithub: Boolean get() = source == "github"
}

object RecentFileSource {
    const val GITHUB = "github"
    const val LOCAL = "local"
}
