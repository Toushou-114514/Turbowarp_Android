# Material Design 3 迁移说明

本目录源码已从原 framework Theme.Material 迁移到 **Material Components 1.12.0 + Material3 DayNight**，
手工构建链在本机（Android/bionic）跑通，产物已覆盖上层目录的 `turbowarp_android.apk`。

## 构建方式

```sh
export ANDROID_JAR="$HOME/code/accelbox/build/android-34/android.jar"   # 完整 android.jar
export D8JAR="$HOME/tools/r8.jar"                                       # D8 8.5.35
bash build-native.sh
```

工具链：Termux aapt2 16.0（`$HOME/tools/aapt2w`，含依赖库在 `~/tools/aapt2lib`）→
javac → D8 8.5.35 → zipalign → apksigner。
Material 依赖闭包由 `tools/fetch_deps.py` 下载到 `.deps/`（59 jars / 25 资源包）。

产物：`build/turbowarp_android.apk`（14 MB，含完整 TurboWarp 编辑器网页 + 3 款字体）。

## 改动清单（对应 m3.material.io 规范）

### 主题与颜色 — `res/values/`
- `styles.xml`：`AppTheme` 父级改为 `Theme.Material3.DayNight.NoActionBar`。
  定义完整 M3 color roles：primary/onPrimary/primaryContainer/onPrimaryContainer、
  secondary、tertiary、error、surface/onSurface/surfaceVariant、
  surfaceContainer*、outline/onSurfaceVariant 等（对应 Color / Theming 规范）。
- `colors.xml` / `values-night/colors.xml`：浅色 + 深色两套 M3 角色，
  以 TurboWarp 红为种子色（Dynamic Color 的静态方案）。
- `ShapeAppearance.TW.Small/Medium/Large`：形状令牌（small 8dp / medium 16dp / large 28dp），
  对应 Shape 规范，不再手写 drawable 圆角。

### Ui.java — 全局样式中心
- 颜色改为从 M3 主题 `?attr` 解析（`colorPrimary`、`colorSurface*`、`colorOnSurface*`），
  不再硬编码。
- `text()` 套用 M3 排版 `TextAppearance_Material3_*`（bodyLarge/titleMedium/labelMedium…），
  对应 Typography 规范。
- `applyTheme()` 通过 `AppCompatDelegate.setDefaultNightMode()` 驱动 DayNight。
- 新增 `dialog()`：统一返回 `MaterialAlertDialogBuilder`。

### 组件替换
| 原组件 | M3 组件 | 规范 |
|---|---|---|
| 手写 FrameLayout 顶栏 | `MaterialToolbar` + menu | Top app bars |
| 手写 TextView "+" FAB | `FloatingActionButton` | FAB |
| 手写圆角卡片 | `MaterialCardView`（shapeAppearance + elevation） | Cards / Elevation |
| `AlertDialog.Builder` | `MaterialAlertDialogBuilder` | Dialogs |
| `ProgressDialog` | `CircularProgressIndicator` + Material dialog | Progress indicators |
| `Switch` | `MaterialSwitch` | Switches |
| 勾选 TextView | `MaterialRadioButton` | Radio buttons |
| 状态栏/导航栏硬编码色 | M3 `colorSurface`/`colorSurfaceContainer` | System bars |

### 基类
- 3 个 Activity 改为 `androidx.appcompat.app.AppCompatActivity`（Material3 主题与
  MaterialAlertDialogBuilder 依赖 AppCompat 的 ContextThemeWrapper）。

## 保留行为
- 品牌色主题（8 预设 + 自定义 RGB）、深色模式（自动/浅/深）、高对比度、语言切换逻辑不变。
- WebView 编辑器、JS↔Native 桥、项目存取/导入导出逻辑完全未改。
- 原 APK 备份：`../turbowarp_android.apk.bak-pre-m3`。

## 说明
- 源码基线为 GitHub 仓库 11-15 版本，不含 11-20 的字体/设置页改版；
  但 assets 已并入旧 APK 的完整编辑器网页与 3 款字体，功能未缺失。
- 本机无 adb，未做设备运行时截图验证；构建期已通过 aapt2 资源链接、javac、D8、签名与
  APK 内容校验（Material 类、M3 主题、编辑器资源均在包内）。
