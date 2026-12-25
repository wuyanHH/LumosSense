# LumosSense（趣味手电筒）架构与设计知识文档

> 面向后续维护与迭代的单一架构事实源（Single Source of Truth）。

## 1. 模块与目录分层

| 目录 / 文件 | 职责说明 |
| :--- | :--- |
| `MainActivity.kt` | 宿主 Activity；配置深色透明 `enableEdgeToEdge` 与关闭导航栏强制对比度遮罩；按压模式下拦截音量键 `+/-` 并过滤 `repeatCount > 0` 长按重复事件。 |
| `viewmodel/FlashlightViewModel.kt` | 统一状态调度枢纽；严格分离低频配置状态 (`FlashlightUiState`) 与 60FPS 实时状态 (`FlashlightRealtimeState`)，通过 `engineWakeChannel` 实现休眠态零延迟唤醒。 |
| `viewmodel/BrightnessCalculator.kt` | 纯函数数学公式库（零 Android 依赖）：光能/风能/手摇/俯仰/指南针跨零点最短夹角，以及**手压发电储能叠加与放电衰减步进模型**。 |
| `data/torch/TorchManager.kt` | Camera2 后置闪光灯驱动与节流控制，支持逻辑/物理多摄择优、`onTorchStrengthLevelChanged` 双向同步及硬件诊断。 |
| `data/torch/TorchBrightnessMapper.kt` | 归一化亮度 `[0, 1]` 与整数物理档位 `[1, maxLevel]` 的双向映射（`ADAPTIVE` / `PERCEPTUAL` / `LINEAR`）。 |
| `data/sensor/*` | 6 类传感器管理器（光感、麦克风吹气、加速度、翻转扣放、俯仰角、罗盘方位），统一遵循 `onAppResume` 注册、`onAppPause` 注销原则。 |
| `data/preference/FlashlightPreferences.kt` | 整数口径持久化配置，含旧版主题到冷月光（`MOONLIGHT`）的一次性平滑迁移。 |
| `util/MorseCodeUtil.kt` | 国际标准摩斯电码编解码器；支持 `sanitizeInput()` 严格过滤中文与非法符号、`hasUnsupportedChars()` 检测，并输出按字符分组的 `MorseCharGroup` 序列。 |
| `data/update/UpdateRepository.kt` | 本地版本演进日志仓库 + 真实 GitHub 仓库版本更新检测（优先 Releases，404 自动降级 Tags）。 |
| `ui/components/AtmosphericTorchStage.kt` | 原创电影级双层水晶玻璃灯杯 + 双光锥丁达尔体积光束舞台 + 极清晰开/关按钮 + 滑动调光语义提示 `BeamWaveArcIndicator`。 |
| `ui/components/CommonSheetComponents.kt` | 统一复用组件库：核心抽屉壳 **`LumosBottomSheet`**（内置 Edge-to-Edge 透明/同色小白条适配）、动画弹窗、扁平分区、开关行、胶囊预设行。 |
| `ui/components/ModeGridListSheet.kt` | 单列一体通栏玩法列表抽屉，完整无截断展示全部 9 种玩法说明。 |
| `ui/components/ModeParamsSheet.kt` | 当前模式参数微调抽屉（右下角常用入口）。 |
| `ui/components/AppSettingsSheet.kt` | 极简全局软件设置抽屉（左下角齿轮入口）：光束色调 4 选 1、后台常亮、硬件能力与更新记录。 |
| `ui/screens/MainScreen.kt` | 无顶栏全屏沉浸式主屏幕 + 底部三段式极简悬浮控制坞 + 固定高度字符对齐 `MorseVisualizerStrip`。 |
| `service/FlashlightTileService.kt` | Android 系统快捷设置磁贴服务。 |

## 2. 光学舞台与硬件档位设计规范

- **全模式统一原创造型：冷月水晶玻璃灯杯 + 流线微收哑光深空筒身**
  - **双光锥丁达尔体积光束**：外层广角大 V 光锥随亮度同时驱动射程与天幕亮度，内层高密冰白雾柱形成空气层次。
  - **立体双层透明水晶玻璃灯杯**：7dp 高半透明水晶外壁 + 顶/底折射高光弧 + 液态无硬边发光池。
  - **极清晰开/关按钮**：关闭态沉静暗凹槽（`White 14%` 细边 + `White 36%` 图标）；开启态注入柔和主题色背光填充、高亮发光描边（`1.5dp`）与纯净纯白图标。
  - **按压手电模式**沿用同款机身，按钮切换为按压图标并在外圈叠加实时储能进度弧环（`140dp` 舒适触控热区）。
  - **硬件档数分段吸附 + 100 级屏幕光影**：离散物理机型（`maxStrengthLevel in 2..8`）滑动按档位吸附，屏幕光束忠实按百分比结合人眼感知曲线（`0.36f + 0.64f * beamIntensity^0.75`）细腻呈现，玩法列表动态展示当前硬件真实能力。
  - **GitHub 版本检测**：仅在用户手动点击「检查更新」时发起单次只读 HTTPS 请求，优先查询 `/releases/latest`，404 自动降级 `/tags`。
  - 桌面应用图标（`ic_launcher_foreground.xml` / `ic_launcher_monochrome.xml` / 5 套 `mipmap-*` PNG）与该造型 100% 同源。

## 3. 摩斯电码编解码与零抖动可视化

- **输入约束**：仅允许英文字母 `A-Z`（自动转大写）、数字 `0-9` 与单空格（上限 20 字符）；非法输入与中文自动通过 `MorseCodeUtil.sanitizeInput` 过滤并给出柔和提示。
- **字符常亮与点划对齐**：`MorseSequence.groups` 记录每个字符的 `startTimingIndex..endTimingIndex` 闭区间；`MorseVisualizerStrip` 锁定固定行高 `38.dp`（上行字符 `20.dp` 关闭 `includeFontPadding` + 下行点划 `12.dp`），**当前播报字母在自身全部点划期间保持稳定常亮**，下方点划精确脉冲高亮且零布局抖动。

## 4. 全应用 Edge-to-Edge 底部小白条兼容规范

- **主窗口**：`MainActivity` 调用 `enableEdgeToEdge(dark(TRANSPARENT))` 并在 API 29+ 禁用 `isNavigationBarContrastEnforced`；`values-v29/themes.xml` 同步配置 `android:enforceNavigationBarContrast="false"`。
- **底部抽屉**：所有抽屉统一复用 `LumosBottomSheet`，内部通过：
  1. `contentWindowInsets = { WindowInsets(0, 0, 0, 0) }`；
  2. `ConfigureEdgeToEdgeSheetWindow(barColor = DarkSurface)` 将 `DialogWindow.navigationBarColor` 显式同步为抽屉表面色 `DarkSurface` 并清除 `FLAG_TRANSLUCENT_NAVIGATION`；
  3. `SettingsFlatSection` 不叠加异色半透明底色，末尾统一追加 `Spacer(modifier = Modifier.navigationBarsPadding())`。

## 5. 单元测试覆盖

- `BrightnessCalculatorTest`：风能/手摇自定义阈值、光能正/反转、罗盘跨零点夹角、手压发电储能叠加与保持期后平滑衰减。
- `MorseCodeUtilTest`：偶数亮灭时序对齐、`groups` 字符映射、空/非法输入回退、`sanitizeInput` 过滤中文与特殊符号。
- `TorchBrightnessMapperTest`：多级与单级硬件双向亮度映射边界校验。
