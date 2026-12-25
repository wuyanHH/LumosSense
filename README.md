# 🔦 LumosSense (趣味手电筒)

> 一款极简现代、兼具高奢黑金视觉与 9 大传感器硬件联动的旗舰级 Android 趣味手电筒应用。

---

## 🌟 9 大核心玩法矩阵

| 模式标识 | 玩法名称 | 核心联动传感器与物理机制 | 视觉呈现与交互特性 |
| :--- | :--- | :--- | :--- |
| **`NORMAL`** | **常规手电** | 纯净底层驱动调光，支持 5% ~ 100% 100 级屏幕感知光影与物理档位自动映射 | 全屏无顶栏纯净舞台，滑动时显示「调节亮度」与当前物理档位语义提示 |
| **`SOLAR`** | **光能手电** | 环境光敏感应器 ([`Sensor.TYPE_LIGHT`])，0 ~ 2000 Lux 范围映射 | 支持正向与暗处补光反转模式 |
| **`WIND`** | **风能手电** | 底层 PCM 原始流音频录制 ([`AudioRecord`]) 吹气声压检测 (30 ~ 90 dB) | 关灯自动释放麦克风保护隐私，快速关开串行防丢 |
| **`SHAKE`** | **手摇手电** | 三轴加速度计 ([`Sensor.TYPE_ACCELEROMETER`]) G-Force 动能检测 | 模拟机械飞轮惯性：快速蓄能增亮，停止摇晃平滑衰减 |
| **`PRESS`** | **按压手电** | 物理音量键 `+/-` 与屏幕按钮单次事件拦截，储能叠加模型 | 统一 CNC 光学机身 + 按钮外圈储能进度光环，反复充能越按越亮，停按平滑衰减 |
| **`PITCH`** | **俯仰手电** | 重力向量三维三角投影计算 Pitch 俯仰姿态角 ([-90°, +90°]) | 完整无遮挡**航空地平仪仪表盘** + 下置紧凑开关胶囊 |
| **`COMPASS`** | **指南针手电** | 旋转矢量融合传感器 ([`TYPE_ROTATION_VECTOR`]) 360° 罗盘方位 | 完整无遮挡**航海级罗盘仪表盘**（零 GC 渲染）+ 目标探照锁定光 |
| **`SOS`** | **摩斯电码** | 国际通用摩斯电码编解码引擎，严格限制英文 A-Z / 数字 0-9 / 空格 | 固定高度零抖动节奏条，**当前字母常亮显示**，下方点划精确脉冲高亮 |
| **`STROBE`** | **定格频闪** | 1Hz ~ 30Hz 高频极速定时调度硬件光脉冲 | 首次进入弹出光敏安全提示，精确占空比定格旋转叶片与水滴 |

---

## 🛡️ 智能硬件防护、无级调光与系统集成

- **OriginOS 7 / Android 13+ 无级调光深化**：
  - 自动扫描逻辑相机与 API 28+ 物理子相机中的全部后置闪光灯通道，择优选择最大亮度级数的一路；
  - 提供 **智能自适应 / 人眼感知 / 硬件线性** 三套调光曲线，搭配 **35ms Binder IPC 节流（末帧必达）** 与 **vivo / OriginOS 兼容预热模式**；
  - 支持监听系统控制中心 `onTorchStrengthLevelChanged` 双向同步，并在全局设置底部提供 **硬件实测诊断面板**。
- **快捷设置磁贴 (`FlashlightTileService`)**：
  - 下拉系统控制中心一键按已保存亮度与曲线启停手电筒，实时同步物理档位百分比，**长按磁贴直达主界面**。
- **底部极简三段式控制坞（单手顺手布局）**：
  - **左下角齿轮**打开极简 **`AppSettingsSheet`**（精简为「照明与氛围」「设备与关于」2 个分区，支持 GitHub 检查更新 + 轻量 `Toast` 提示与新版弹窗）；
  - **中间主胶囊**点击或轻上滑展开单列通栏玩法列表 **`ModeGridListSheet`**（完整无截断展示描述）；
  - **右下角推子**打开常用的 **`ModeParamsSheet`**，聚焦当前模式参数微调（离散物理档位支持横向平滑滑动）。
- **架构与设计文档**：详见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。
- **智能扣放平滑熄灭 (`FLIP`) & 屏幕补光色温**：
  - 重力 + 距离双模防误触，扣放自动平滑熄灭；亮灯期间自动挂载 `FLAG_KEEP_SCREEN_ON`；
  - 屏幕补光支持 **暖琥珀 / 日光白 / 护眼红光** 三种色温预设，无闪光灯兜底高亮度白底时顶栏自动切换高对比度深色文字。

---

## ⚡ 极客性能与工程优化

1. **高低频状态彻底分层**：拆分 `FlashlightUiState` 与 `FlashlightRealtimeState`，并配合派生布尔流 `.map { ... }.distinctUntilChanged()` 根除 60FPS 无谓重组。
2. **前后台闭环与低功耗休眠**：默认切后台自动熄灭并置关灯态（杜绝重亮）；可选常规模式后台常亮保活且回前台零闪灭；空闲熄灭态进入事件可唤醒休眠。
3. **线程安全与零 GC 优化**：`TorchManager` 加锁保护并发读写并抑制高频回执误关灯；`AudioRecord` 串行启停并在协程 `finally` 块统一释放；罗盘与俯仰仪预缓存文本与 `Path`。
4. **R8 深度瘦身与零 Error 质量门禁**：清理 15 个未引用 PNG 资源、冗余逻辑与伪联网检查更新，单包体积仅 **1.45 MB**，单元测试 **12/12 通过**，`lintDebug` **0 Error**。

---

## 📂 规范工程架构目录

```
FunFlashlight/
├── app/                                    # Android 核心应用模块
│   ├── src/main/
│   │   ├── java/com/example/lumossense/
│   │   │   ├── data/
│   │   │   │   ├── preference/             # 偏好持久化与色温枚举 (FlashlightPreferences)
│   │   │   │   ├── sensor/                 # 6 大传感器驱动 (Light, Audio, Shake, Pitch, Compass, Flip)
│   │   │   │   ├── torch/                  # 闪光灯驱动、调光曲线映射与硬件诊断 (TorchManager, TorchBrightnessMapper)
│   │   │   │   └── update/                 # 本地版本演进日志仓库 (UpdateModels, UpdateRepository)
│   │   │   ├── service/                    # 系统快捷设置磁贴 (FlashlightTileService)
│   │   │   ├── ui/
│   │   │   │   ├── components/             # 仪表盘、零抖动调光控件、双设置抽屉与公共动效组件
│   │   │   │   ├── screens/                # 沉浸式主交互大屏 (MainScreen)
│   │   │   │   └── theme/                  # 暗黑黑金主题与 14 枚统一线性矢量图标 (AppIcons)
│   │   │   ├── util/                       # 摩斯电码时序与码元同步算法 (MorseCodeUtil)
│   │   │   ├── viewmodel/                  # 分层状态 ViewModel 与纯亮度计算器 (BrightnessCalculator)
│   │   │   └── MainActivity.kt             # Edge-to-Edge 深色宿主与原味音量键脉冲拦截
│   │   └── AndroidManifest.xml             # 权限、竖屏配置与快捷磁贴声明
│   ├── src/test/                           # JVM 单元测试 (TorchBrightnessMapper, MorseCodeUtil, BrightnessCalculator)
│   ├── build.gradle.kts                    # 编译脚本 (v1.1 / Build 2，R8 混淆与多架构分包)
│   └── proguard-rules.pro                  # ProGuard / R8 规则
├── release/                                # 本地版本发布归档 (APK 由 .gitignore 忽略)
│   ├── v1.0/
│   └── v1.1/
├── gradle/                                 # Gradle Wrapper 与依赖版本表 (libs.versions.toml)
└── README.md                               # 项目完整工程与技术文档
```

---

## 🛠️ 构建与测试说明

- **编译工具链**：Gradle 9.x + Android Gradle Plugin 9.0.1 + Kotlin 2.3.20 + Jetpack Compose
- **目标 SDK**：`compileSdk = 36`, `targetSdk = 36`, `minSdk = 24` (Android 7.0+)
- **当前版本**：`v1.1` (`versionCode = 2`)
- **常用命令**：
  ```bash
  ./gradlew testDebugUnitTest   # 运行全部 JVM 单元测试
  ./gradlew lintDebug           # 静态质量检查（0 Error）
  ./gradlew assembleDebug       # 构建 Debug 调试包
  ./gradlew assembleRelease     # 构建 Release 发布包（多架构分包 + 通用包）
  ```
- **最新正式发布产物**：
  - `release/v1.1/FunTorch-v1.1-arm64-v8a.apk`：**1.67 MB**（主流 64 位手机推荐）
  - `release/v1.1/FunTorch-v1.1-universal.apk`：**1.72 MB**（全架构通用包）
  - `release/v1.1/FunTorch-v1.1-armeabi-v7a.apk`：**1.67 MB**（老旧 32 位手机）
  - `release/v1.1/FunTorch-v1.1-x86_64.apk`：**1.67 MB**（PC 模拟器 / WSA）
