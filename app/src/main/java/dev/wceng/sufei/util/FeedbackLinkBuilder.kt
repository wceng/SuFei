package dev.wceng.sufei.util

import android.net.Uri

/**
 * 构造 GitHub Issue 反馈链接。
 */
object FeedbackLinkBuilder {
    private const val GITHUB_REPO_OWNER = "wceng"
    private const val GITHUB_REPO_NAME = "SuFei"
    private const val MAX_URL_LENGTH = 8000

    fun buildIssueUri(title: String, body: String? = null): Uri {
        val builder = Uri.Builder()
            .scheme("https")
            .authority("github.com")
            .appendPath(GITHUB_REPO_OWNER)
            .appendPath(GITHUB_REPO_NAME)
            .appendPath("issues")
            .appendPath("new")

        if (title.isNotBlank()) {
            builder.appendQueryParameter("title", title)
        }
        if (!body.isNullOrBlank()) {
            builder.appendQueryParameter("body", body)
        }

        return builder.build()
    }

    fun isUrlTooLong(uri: Uri): Boolean = uri.toString().length > MAX_URL_LENGTH
}
