# 🔦 LumosSense (趣味手电筒)

> 一款极简现代、兼具高奢黑金视觉与 9 大传感器硬件联动的旗舰级 Android 趣味手电筒应用。

---

## 🌟 9 大核心玩法矩阵

| 模式标识 | 玩法名称 | 核心联动传感器与物理机制 | 视觉呈现与交互特性 |
| :--- | :--- | :--- | :--- |
| **`NORMAL`** | **常规手电** | 纯净底层驱动调光，支持 5% ~ 100% 最高亮度设定 | 触觉震动开关，带 60 FPS 平滑 Fade-in / Fade-out 淡入淡出 |
| **`SOLAR`** | **光能手电** | 环境光敏感应器 ([`Sensor.TYPE_LIGHT`])，0 ~ 2000 Lux 范围映射 | 支持常规响应与暗处补光反转模式，动态 Lux 仪表盘刻度 |
| **`WIND`** | **风能手电** | 底层 PCM 原始流音频录制 ([`AudioRecord`]) 吹气气流与声压检测 | 结合 RMS 能量与瞬时峰值，关灯自动挂起麦克风保护隐私 |
| **`SHAKE`** | **手摇手电** | 三轴加速度计 ([`Sensor.TYPE_ACCELEROMETER`]) G-Force 动能检测 | 模拟机械飞轮惯性：快速蓄能增亮，停止摇晃平滑衰减 |
| **`PRESS`** | **按压手电** | 屏幕触控或物理音量键 `+/-` 硬件级底层完全拦截 | 50ms 极速冲高，带高亮保持与慢速指数平滑衰减熄灭 |
| **`PITCH`** | **俯仰手电** | 重力向量三维三角投影计算 Pitch 俯仰姿态角 ([-90°, +90°]) | **航空地平仪仪表盘**：+60° ~ -60° 俯仰标尺阶梯，仰起亮俯倾灭 |
| **`COMPASS`** | **指南针手电** | 旋转矢量融合传感器 ([`TYPE_ROTATION_VECTOR`]) 360° 罗盘方位 | **航海级罗盘仪表盘**：指向预设目标方位角时触发探照锁定光 |
| **`SOS`** | **SOS 求救** | 国际通用摩斯电码转换引擎，支持自定义任意长文本 | 智能点划时序生成器 (`. . . - - - . . .`) 应急爆闪广播 |
| **`STROBE`** | **定格频闪** | 1Hz ~ 30Hz 高频极速微秒级定时调度硬件光脉冲 | 定格旋转风扇叶片与高速下落水滴，无抖动精确占空比控制 |

---

## 🛡️ 智能硬件防护与感知特性

- **📱 智能扣放平滑熄灭 (`FLIP`)**：
  采用重力加速度计与距离感应器双模复合校验。手机屏幕朝下扣放在桌面时 60 FPS 平滑淡出熄灭，保护眼睛与设备电池；拿起手机瞬间无缝淡入恢复。针对躺卧、低头看手机等场景进行了智能死区防误触优化。
- **👁️ 人眼伽马感光矫正 (`Gamma 2.2`)**：
  针对 Android 13+ 物理多级调光机型，引入人眼感知幂律矫正，彻底解决物理 LED 最低档突兀跳变与刺眼问题。
- **💡 屏幕柔和同频补光 (`Screen Light`)**：
  手电筒开启时屏幕呈现微米级金蓝粒子漫反射光晕，支持在设置中一键独立启闭。

---

## ⚡ 极客性能与功耗优化

1. **IPC 调用状态缓存 (Binder Zero-Spam)**：
   在 `TorchManager` 中增加 `lastTorchState` 与 `lastStrengthLevel` 状态缓存，在 60 FPS 平滑循环中若状态未改变则直接拦截底层 Binder 系统 IPC，大幅降低 CPU 开销。
2. **静置熄灭智能低功耗休眠 (Power-Saving Loop)**：
   当手电筒处于关闭且平滑亮度已完全归零时，调光循环自动进入低频休眠 (`100ms`)，并暂停发射冗余 UI State，彻底杜绝 Compose 无意义重组与电量发热消耗。
3. **传感器内存零分配 (Zero-Allocation GC Guard)**：
   在 `CompassManager` 等高频 GAME 级传感器回调中，将旋转矩阵与方位数组全量提取为类字段复用，彻底消除了高频回调中的临时对象分配与垃圾回收抖动 (GC Churn)。
4. **麦克风隐私防护 (Microphone Privacy Protection)**：
   当关闭电源时立即停止麦克风音频录制并释放资源，彻底消除系统通知栏麦克风隐私绿点常驻隐患。

---

## 📂 规范工程架构目录

```
FunFlashlight/
├── app/                                    # Android 核心应用模块
│   ├── src/main/
│   │   ├── java/com/example/lumossense/
│   │   │   ├── data/
│   │   │   │   ├── preference/             # 用户个性化配置持久化 (FlashlightPreferences)
│   │   │   │   ├── sensor/                 # 6大传感器硬件驱动 (Light, Audio, Shake, Pitch, Compass, Flip)
│   │   │   │   └── torch/                  # 闪光灯底层 HAL 驱动与伽马矫正 (TorchManager)
│   │   │   ├── ui/
│   │   │   │   ├── components/             # 仪表盘、罗盘、波轮滑块、模式抽屉与触感大按键
│   │   │   │   ├── screens/                # 沉浸式主交互大屏 (MainScreen)
│   │   │   │   └── theme/                  # 极简暗黑高奢黑金主题与自研矢量子图标集 (AppIcons)
│   │   │   ├── util/                       # 摩斯电码转换与时序算法 (MorseCodeUtil)
│   │   │   ├── viewmodel/                  # 60FPS 渲染插值调光引擎 (FlashlightViewModel)
│   │   │   └── MainActivity.kt             # 主入口宿主与物理音量按键拦截
│   │   └── AndroidManifest.xml             # 系统权限与传感器 Feature 声明
│   ├── build.gradle.kts                    # 核心编译脚本 (启用 R8 混淆与资源极小化压缩)
│   └── proguard-rules.pro                  # Compose 与架构混淆防混淆规则
├── dist/                                   # 正式签名构建产物归档目录
├── gradle/                                 # Gradle Wrapper 与依赖版本表 (libs.versions.toml)
├── README.md                               # 项目完整工程与技术文档
└── .gitignore                              # Git 版本控制忽略规范
```

---

## 🛠️ 构建与编译说明

- **编译工具链**：Gradle 9.x + Android Gradle Plugin 9.0.1 + Kotlin 2.3.20 + Jetpack Compose
- **目标 SDK**：`compileSdk = 36`, `targetSdk = 36`, `minSdk = 24` (Android 7.0+)
- **架构支持**：支持主流 64 位 (`arm64-v8a`)、老旧 32 位 (`armeabi-v7a`)、PC 模拟器 (`x86_64`) 与全架构通用包 (`universal`)
- **构建 Release 发布包**：
  ```bash
  ./gradlew assembleRelease
  ```
- **构建 Debug 调试包**：
  ```bash
  ./gradlew assembleDebug
  ```
- **发布产物归档**：
  - 正式发布包：`release/v1.0/FunTorch-v1.0-arm64-v8a.apk` (版本号 1.0, Build 1)
  - 产物体积：单包仅约 **1.58 MB** (经 R8 深度剪枝与资源收缩)


