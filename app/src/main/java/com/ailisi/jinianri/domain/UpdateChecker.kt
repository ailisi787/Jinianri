package com.ailisi.jinianri.domain

import com.ailisi.jinianri.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

/** GitHub 上发现的一个新版本 */
data class AppUpdate(
    val versionName: String,
    val releaseUrl: String,
    /** 直接下载 APK 的地址（优先 GitHub 资产，其次个人站的稳定入口） */
    val downloadUrl: String,
)

/**
 * 版本检查：只读 GitHub Releases 的公开信息，不上传任何数据。
 *
 * 未登录的 GitHub API 每小时有 60 次配额；启动时最多检查一次、后台每天一次，
 * 远低于限制。网络不可达、返回格式异常或限流时都静默返回 null。
 */
object UpdateChecker {
    private const val API_URL = "https://api.github.com/repos/ailisi787/Jinianri/releases/latest"
    private const val RELEASE_PREFIX = "https://github.com/ailisi787/Jinianri/releases"

    /** 没有 APK 资产时的兜底：个人站的一键下载入口，始终指向最新版 */
    private const val STABLE_DOWNLOAD_URL = "https://wjk.128756.xyz/dl/jinianri"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val versionPattern = Regex("""^[vV]?(\d+(?:\.\d+)*)$""")

    @Serializable
    private data class GithubRelease(
        @SerialName("tag_name") val tagName: String = "",
        @SerialName("html_url") val htmlUrl: String = "",
        val assets: List<GithubAsset> = emptyList(),
    )

    @Serializable
    private data class GithubAsset(
        val name: String = "",
        @SerialName("browser_download_url") val downloadUrl: String = "",
    )

    suspend fun latest(): AppUpdate? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Jinianri/${BuildConfig.VERSION_NAME} (Android)")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val release = json.decodeFromString<GithubRelease>(body)
            val version = normalizeVersion(release.tagName) ?: return@withContext null
            if (!release.htmlUrl.startsWith(RELEASE_PREFIX)) return@withContext null
            val apkUrl = release.assets.firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true) &&
                    it.downloadUrl.startsWith("https://github.com/")
            }?.downloadUrl
            AppUpdate(
                versionName = version,
                releaseUrl = release.htmlUrl,
                downloadUrl = apkUrl ?: STABLE_DOWNLOAD_URL,
            )
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    /** "v1.10" -> "1.10"；不是纯版本号时返回 null */
    fun normalizeVersion(raw: String): String? =
        versionPattern.matchEntire(raw.trim())?.groupValues?.getOrNull(1)

    /** 逐段比较数字版本；latest 比 current 新才返回 true */
    fun isNewer(latest: String, current: String): Boolean {
        val latestParts = normalizeVersion(latest)?.split('.')?.map { it.toInt() } ?: return false
        val currentParts = normalizeVersion(current)?.split('.')?.map { it.toInt() } ?: return false
        val size = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until size) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        return false
    }
}
