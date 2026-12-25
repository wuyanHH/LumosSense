package com.example.lumossense.data.update

/**
 * 版本更新日志记录实体
 *
 * @param version 版本号展示 (如 "v1.1")
 * @param buildCode 内部构建号 (如 2)
 * @param releaseDate 发布日期
 * @param tagline 核心更新亮点简述
 * @param isCurrent 是否为当前运行版本
 * @param categories 模块分类更新细则
 */
data class ReleaseNote(
    val version: String,
    val buildCode: Int,
    val releaseDate: String,
    val tagline: String,
    val isCurrent: Boolean = false,
    val categories: List<ReleaseCategory>
)

/**
 * 更新内容分类区块
 */
data class ReleaseCategory(
    val title: String,
    val items: List<String>
)

/**
 * GitHub 远程仓库版本检查结果
 */
sealed class UpdateCheckResult {
    /** 当前已是最新版本 */
    data class UpToDate(val latestVersion: String) : UpdateCheckResult()

    /** 发现新版本 */
    data class UpdateAvailable(
        val latestVersion: String,
        val releaseNotes: String,
        val htmlUrl: String,
        val apkDownloadUrl: String? = null,
        val publishedDate: String? = null
    ) : UpdateCheckResult()

    /** 网络或接口异常（消息已完成友好中文化） */
    data class Error(val message: String) : UpdateCheckResult()
}
