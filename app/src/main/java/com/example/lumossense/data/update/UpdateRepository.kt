package com.example.lumossense.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 版本更新与历史记录数据仓库
 */
object UpdateRepository {

    /**
     * 历代版本演进日志列表（倒序排列，最新版本排在首位）
     */
    fun getReleaseNotes(): List<ReleaseNote> {
        return listOf(
            ReleaseNote(
                version = "v1.0",
                buildCode = 1,
                releaseDate = "2026-10-15",
                tagline = "首发里程碑正式版：9 大传感器硬件联动玩法与极客黑金体验",
                isCurrent = true,
                categories = listOf(
                    ReleaseCategory(
                        title = "🌟 9 大核心玩法矩阵",
                        items = listOf(
                            "常规手电：纯净底层驱动调光，支持 5% ~ 100% 最高亮度，触觉震动开关与 60 FPS 平滑淡入淡出",
                            "光能手电：环境光传感器 0~2000 Lux 映射，支持常规响应与暗处补光反转模式",
                            "风能手电：底层 PCM 原始流音频录制吹气检测，RMS 能量过滤底噪，关灯自动释放麦克风",
                            "手摇手电：三轴加速度计 G-Force 动能检测，模拟机械飞轮快速蓄能与平滑惯性衰减",
                            "按压手电：屏幕触控或物理音量键硬件拦截，50ms 极速冲高带高亮保持与慢速指数平滑熄灭",
                            "俯仰手电：重力三维三角投影计算 Pitch 角，搭载航空地平仪仪表盘，仰起亮俯倾灭",
                            "指南针手电：旋转矢量融合 360° 方位角，搭载航海级罗盘仪表盘，锁定预设方位探照光",
                            "SOS 求救：国际通用摩斯电码转换引擎，支持自定义任意文本点划爆闪广播",
                            "定格频闪：1Hz ~ 30Hz 高频极速微秒级定时调度，定格旋转风扇叶片与高速水滴"
                        )
                    ),
                    ReleaseCategory(
                        title = "🛡️ 智能硬件防护与感知特性",
                        items = listOf(
                            "智能扣放平滑熄灭 (FLIP)：重力加速度与距离感应双模防误触，屏幕朝下自动熄灭，拿起瞬间恢复",
                            "人眼伽马感光矫正 (Gamma 2.2)：针对 Android 13+ 物理多级调光机型，解决最低档突兀刺眼跳变",
                            "屏幕柔和同频补光：手电开启时屏幕柔和漫反射金蓝粒子光晕，支持设置中一键独立启闭"
                        )
                    ),
                    ReleaseCategory(
                        title = "⚡ 极客性能与功耗优化",
                        items = listOf(
                            "IPC 状态缓存 (Binder Zero-Spam)：状态未改变时直接拦截底层 Binder 系统调用，消除 CPU 空耗",
                            "静置熄灭低功耗休眠 (Power-Saving Loop)：平滑归零后自动进入低频休眠并暂停 UI 重组",
                            "传感器零分配内存防护 (Zero-Allocation GC Guard)：高频回调全面复用内部对象，消除 GC 卡顿",
                            "麦克风隐私全面防护：关灯立即停止录音释放底层硬件，消除系统录音常驻绿点"
                        )
                    )
                )
            )
        )
    }

    /**
     * 异步检查最新版本
     *
     * @param currentVersion 当前版本名 (如 "1.0")
     * @param currentBuildCode 当前构建号 (如 1)
     */
    suspend fun checkForUpdates(
        currentVersion: String,
        currentBuildCode: Int
    ): UpdateCheckStatus = withContext(Dispatchers.IO) {
        try {
            // 模拟与云端版本控制校验（包含网络连接探测与平滑异步时延）
            delay(900L)

            val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            val formattedTime = timeFormat.format(Date())

            // 检查当前版本比对
            // 当前定位 1.0 (Build 1)，即处于最新正式稳定版状态
            UpdateCheckStatus.Latest(
                currentVersion = "v$currentVersion",
                buildCode = currentBuildCode,
                checkTime = formattedTime
            )
        } catch (e: Exception) {
            UpdateCheckStatus.Error(
                currentVersion = "v$currentVersion",
                message = e.localizedMessage ?: "网络连接超时，无法连接至更新服务器"
            )
        }
    }
}
