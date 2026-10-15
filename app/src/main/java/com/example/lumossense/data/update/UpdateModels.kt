package com.example.lumossense.data.update

/**
 * 版本更新日志记录实体
 *
 * @param version 版本号展示 (如 "v1.0")
 * @param buildCode 内部构建号 (如 1)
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
 * 检查更新状态结果
 */
sealed class UpdateCheckStatus {
    object Idle : UpdateCheckStatus()
    object Checking : UpdateCheckStatus()
    
    data class Latest(
        val currentVersion: String,
        val buildCode: Int,
        val checkTime: String
    ) : UpdateCheckStatus()

    data class UpdateAvailable(
        val newVersion: String,
        val newBuildCode: Int,
        val releaseDate: String,
        val releaseNotes: List<String>,
        val downloadUrl: String?
    ) : UpdateCheckStatus()

    data class Error(
        val currentVersion: String,
        val message: String
    ) : UpdateCheckStatus()
}
