package com.ailisi.jinianri.domain

import com.ailisi.jinianri.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

/** GitHub 上发现的一个新版本 */
data class AppUpdate(
    val versionName: String,
    val releaseUrl: String,
    /** 直接下载 APK 的地址（优先个人站稳定高速入口，其次镜像/GitHub 资产） */
    val downloadUrl: String,
)

/**
 * 版本检查：只读 GitHub Releases 的公开信息，不上传任何数据。
 *
 * 先直连 GitHub API；国内网络不可达或限流时自动回退镜像接口，并在下载链接上
 * 优先走国内可直达的镜像/个人站高速通道。网络不可达或格式异常时静默返回 null。
 */
object UpdateChecker {
    private const val API_URL = "https://api.github.com/repos/ailisi787/Jinianri/releases/latest"
    private const val MIRROR_API_URL = "https://gh-proxy.com/https://api.github.com/repos/ailisi787/Jinianri/releases/latest"
    private const val RELEASE_PREFIX = "https://github.com/ailisi787/Jinianri/releases"

    /** 国内高速直连入口：始终指向个人服务器托管的最新稳定 APK */
    private const val STABLE_DOWNLOAD_URL = "https://wjk.128756.xyz/dl/jinianri"

    private const val MAX_RESPONSE_BYTES = 256 * 1024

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
        fetchRelease(API_URL) ?: fetchRelease(MIRROR_API_URL)
    }

    private suspend fun fetchRelease(endpoint: String): AppUpdate? {
        var connection: HttpURLConnection? = null
        return try {
            coroutineContext.ensureActive()
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Jinianri/${BuildConfig.VERSION_NAME} (Android)")
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = connection.inputStream.use { stream ->
                val buffer = ByteArray(4096)
                val out = ByteArrayOutputStream()
                while (true) {
                    coroutineContext.ensureActive()
                    val count = stream.read(buffer)
                    if (count < 0) break
                    if (out.size() + count > MAX_RESPONSE_BYTES) return null
                    out.write(buffer, 0, count)
                }
                out.toString("UTF-8")
            }
            val release = json.decodeFromString<GithubRelease>(body)
            val version = normalizeVersion(release.tagName) ?: return null
            if (!release.htmlUrl.startsWith(RELEASE_PREFIX)) return null
            AppUpdate(
                versionName = version,
                releaseUrl = release.htmlUrl,
                downloadUrl = STABLE_DOWNLOAD_URL,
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

    /** 逐段比较数字版本（Long 防溢出）；latest 比 current 新才返回 true */
    fun isNewer(latest: String, current: String): Boolean {
        val latestParts = normalizeVersion(latest)?.split('.')?.mapNotNull { it.toLongOrNull() }
        val currentParts = normalizeVersion(current)?.split('.')?.mapNotNull { it.toLongOrNull() }
        val rawLatest = normalizeVersion(latest)?.split('.') ?: return false
        val rawCurrent = normalizeVersion(current)?.split('.') ?: return false
        if (latestParts == null || currentParts == null ||
            latestParts.size != rawLatest.size || currentParts.size != rawCurrent.size
        ) return false
        val size = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until size) {
            val l = latestParts.getOrElse(i) { 0L }
            val c = currentParts.getOrElse(i) { 0L }
            if (l != c) return l > c
        }
        return false
    }
}
