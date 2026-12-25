package com.example.lumossense.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

/**
 * 版本更新日志与 GitHub 远程仓库版本检测仓库
 *
 * 仅在用户主动点击「检查更新」时发起单次只读 HTTPS GET 请求（零第三方依赖、零后台轮询）：
 * 1. 内置 60 秒轻量内存结果缓存，避免反复打开设置页或连点触发 GitHub API 403 限流；
 * 2. 优先查询 GitHub Latest Release 并智能匹配 `arm64-v8a` / `universal` APK 直链；
 * 3. 若仓库尚未发布 Release（返回 404），自动降级检索 Git Tags 列表并选取最高语义化版本号；
 * 4. 全部网络与接口异常统一翻译为清晰易懂的中文提示。
 */
object UpdateRepository {

    private const val GITHUB_REPO = "wuyanHH/LumosSense"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$GITHUB_REPO/releases/latest"
    private const val TAGS_API = "https://api.github.com/repos/$GITHUB_REPO/tags?per_page=10"
    const val RELEASES_PAGE_URL = "https://github.com/$GITHUB_REPO/releases"
    private const val TIMEOUT_MS = 6000
    private const val CACHE_TTL_MS = 60_000L

    @Volatile
    private var cachedResult: UpdateCheckResult? = null

    @Volatile
    private var cachedAtMs: Long = 0L

    /**
     * 获取最近一次内存缓存的版本检查结果（用于在重新打开设置页时直接回显状态）
     */
    fun getLastCachedResult(): UpdateCheckResult? = cachedResult

    /**
     * 清空内存缓存（主要供单元测试或强制重查使用）
     */
    fun clearCache() {
        cachedResult = null
        cachedAtMs = 0L
    }

    /**
     * 语义化版本号比较（自动剥离 `v`/`V` 前缀并逐段按整数比较）
     *
     * @return 正数表示 [remoteVersion] 新于 [localVersion]，0 表示相同，负数表示较旧
     */
    fun compareVersions(remoteVersion: String, localVersion: String): Int {
        val remoteParts = parseVersionParts(remoteVersion)
        val localParts = parseVersionParts(localVersion)
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return 0
    }

    private fun parseVersionParts(version: String): List<Int> {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
        return cleaned
            .split('.', '-', '_')
            .mapNotNull { segment ->
                segment.takeWhile { it.isDigit() }.toIntOrNull()
            }
            .ifEmpty { listOf(0) }
    }

    /**
     * 从 GitHub Release assets JSON 数组中优先挑选适合主流手机的 APK 直链
     */
    private fun pickPreferredApkUrl(assets: JSONArray?): String? {
        if (assets == null || assets.length() == 0) return null
        var universalUrl: String? = null
        var fallbackApkUrl: String? = null
        for (i in 0 until assets.length()) {
            val item = assets.optJSONObject(i) ?: continue
            val name = item.optString("name").lowercase()
            val url = item.optString("browser_download_url").takeIf { it.isNotBlank() } ?: continue
            if (!name.endsWith(".apk")) continue
            if (name.contains("arm64")) return url
            if (name.contains("universal") && universalUrl == null) universalUrl = url
            if (fallbackApkUrl == null) fallbackApkUrl = url
        }
        return universalUrl ?: fallbackApkUrl
    }

    /**
     * 检索 GitHub 仓库最新版本（运行于 [Dispatchers.IO]）
     */
    suspend fun checkLatestVersionFromGitHub(
        currentVersion: String,
        forceRefresh: Boolean = false
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val existing = cachedResult
        if (!forceRefresh && existing != null && (nowMs - cachedAtMs) in 0L..CACHE_TTL_MS) {
            return@withContext existing
        }

        val result = try {
            // 1. 优先查询 Latest Release
            val releaseResp = httpGet(LATEST_RELEASE_API)
            when (releaseResp.code) {
                HttpURLConnection.HTTP_OK -> {
                    val json = JSONObject(releaseResp.body)
                    val tag = json.optString("tag_name").trim()
                    if (tag.isNotEmpty()) {
                        val htmlUrl = json.optString("html_url").ifBlank { RELEASES_PAGE_URL }
                        val notes = json.optString("body").trim()
                        val publishedDate = json.optString("published_at").take(10).ifBlank { null }
                        val apkUrl = pickPreferredApkUrl(json.optJSONArray("assets"))
                        if (compareVersions(tag, currentVersion) > 0) {
                            UpdateCheckResult.UpdateAvailable(
                                latestVersion = tag,
                                releaseNotes = notes,
                                htmlUrl = htmlUrl,
                                apkDownloadUrl = apkUrl,
                                publishedDate = publishedDate
                            )
                        } else {
                            UpdateCheckResult.UpToDate(tag)
                        }
                    } else {
                        UpdateCheckResult.UpToDate("v$currentVersion")
                    }
                }
                HttpURLConnection.HTTP_NOT_FOUND -> queryLatestFromTags(currentVersion)
                HttpURLConnection.HTTP_FORBIDDEN -> UpdateCheckResult.Error("请求过于频繁，请稍后再试")
                else -> UpdateCheckResult.Error("GitHub 接口暂时不可用 (${releaseResp.code})")
            }
        } catch (_: SocketTimeoutException) {
            UpdateCheckResult.Error("连接 GitHub 超时，请检查网络或代理")
        } catch (_: UnknownHostException) {
            UpdateCheckResult.Error("无法解析 GitHub 地址，请确认网络已连接")
        } catch (_: Exception) {
            UpdateCheckResult.Error("检查更新失败，请稍后重试")
        }

        // 仅缓存成功结果，错误允许用户立即重试
        if (result !is UpdateCheckResult.Error) {
            cachedResult = result
            cachedAtMs = System.currentTimeMillis()
        }
        result
    }

    private fun queryLatestFromTags(currentVersion: String): UpdateCheckResult {
        val tagsResp = httpGet(TAGS_API)
        if (tagsResp.code == HttpURLConnection.HTTP_FORBIDDEN) {
            return UpdateCheckResult.Error("请求过于频繁，请稍后再试")
        }
        if (tagsResp.code != HttpURLConnection.HTTP_OK) {
            return UpdateCheckResult.Error("无法读取仓库标签 (${tagsResp.code})")
        }
        val arr = JSONArray(tagsResp.body)
        var bestTag: String? = null
        for (i in 0 until arr.length()) {
            val name = arr.optJSONObject(i)?.optString("name")?.trim().orEmpty()
            if (name.isEmpty()) continue
            if (bestTag == null || compareVersions(name, bestTag) > 0) {
                bestTag = name
            }
        }
        if (bestTag == null) {
            return UpdateCheckResult.UpToDate("v$currentVersion")
        }
        return if (compareVersions(bestTag, currentVersion) > 0) {
            UpdateCheckResult.UpdateAvailable(
                latestVersion = bestTag,
                releaseNotes = "GitHub 仓库已推送新版本标签 $bestTag，可前往发布页查看详情。",
                htmlUrl = RELEASES_PAGE_URL
            )
        } else {
            UpdateCheckResult.UpToDate(bestTag)
        }
    }

    private data class HttpResponse(val code: Int, val body: String)

    private fun httpGet(urlString: String): HttpResponse {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "LumosSense-Android")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            HttpResponse(code, body)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * 历代版本演进日志列表（倒序排列，最新版本排在首位）
     */
    fun getReleaseNotes(): List<ReleaseNote> {
        return listOf(
            ReleaseNote(
                version = "v1.1",
                buildCode = 2,
                releaseDate = "2026-12-25",
                tagline = "电影级冷月光学舞台正式版：AGSL 体积光束与物理像素 SDF 零锯齿灯头、平滑按压储能、横向滑动档位与 GitHub 更新检测",
                isCurrent = true,
                categories = listOf(
                    ReleaseCategory(
                        title = "光学舞台与视觉美学",
                        items = listOf(
                            "全屏沉浸无顶栏舞台 + 底部极简三段式悬浮控制坞（左设置 / 中玩法抽屉 / 右常用微调）",
                            "Android 13+ GPU AGSL 体积光束着色器 + 8-bit 抖动，熄灭态纯粹单调纵向暮蓝渐变",
                            "解析型物理像素椭圆 SDF 零锯齿光学玻璃灯头：暗金属薄压环 + 炽白光学核心 + 清透菲涅尔薄环",
                            "按压手电独立满量程储能充能（解除低档亮度锁死），外圈进度弧与百分比统一无回弹弹簧平滑动画",
                            "滑动调光时淡入双弧虚线光波指示器，清晰提示当前档位/上限，并修复首次滑动空震动缺陷",
                            "全应用及 3 个底部抽屉无缝适配系统导航小白条，同步重绘逐像素平滑 Adaptive Icon 桌面图标"
                        )
                    ),
                    ReleaseCategory(
                        title = "硬件适配、摩斯电码与版本检测",
                        items = listOf(
                            "常规手电智能适配设备真实物理档位：离散机型分段吸附且提供横向可滑动档位胶囊行",
                            "「SOS求救」升级为「摩斯电码」：严格限定英文 A-Z / 数字 0-9 / 空格，固定高度零抖动且当前字母全程常亮",
                            "设置页精简为「照明与氛围」「设备与关于」2 个紧凑分区，GitHub 发布页入口收拢至更新日志底部",
                            "新增真实 GitHub 仓库版本更新检测（60 秒缓存防限流、APK 直链匹配、Toast 轻量提示与发现新版弹窗）"
                        )
                    )
                )
            ),
            ReleaseNote(
                version = "v1.0",
                buildCode = 1,
                releaseDate = "2026-10-15",
                tagline = "首发里程碑正式版：9 大传感器硬件联动玩法与极客黑金体验",
                isCurrent = false,
                categories = listOf(
                    ReleaseCategory(
                        title = "9 大核心玩法矩阵",
                        items = listOf(
                            "常规 / 光能 / 风能 / 手摇 / 按压 / 俯仰 / 指南针 / 摩斯电码 / 定格频闪全量上线",
                            "智能扣放平滑熄灭 (FLIP) 与屏幕柔和同频氛围补光",
                            "IPC 状态缓存与静置熄灭低功耗休眠"
                        )
                    )
                )
            )
        )
    }
}
