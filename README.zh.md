<p align="center"><img src="twa.png" alt="icon" width="420"></p>

<h1 align="center"> Turbowarp Android</h1>

<p align="center">
  <a href="README.md">繁體中文</a> ·
  <b>简体中文</b> ·
  <a href="README.en.md">English</a>
</p>

> 把完整的 TurboWarp 编辑器装进手机，断网也能打开作品。

---

## 这是什么

Turbowarp Android 把 [TurboWarp](https://turbowarp.org) 编辑器**完整打包在应用内**，打开即用，不需要联网加载。

作品保存在手机本地，可随时导出成 `.sb3` 分享。界面基于 Material Design 3，支持深色模式、8 种主题色、4 种字体和中英双语。

## 功能一览

| 功能 | 说明 |
| --- | --- |
| 离线编辑器 | 编辑器、积木图标、插件页全部内置 |
| 作品列表 | 卡片网格，显示缩略图与修改时间 |
| 保存 / 导出 | 一键保存到本地，或导出 `.sb3` 到「下载」 |
| 分享 | 通过微信、QQ 等直接发送 `.sb3` |
| 导入 | 本地 `.sb3`，或 Scratch 作品链接 / ID |
| 主题 | 8 种预设色 + 自定义取色，深浅模式同步到编辑器 |
| 字体 | 系统默认 / 思源黑体 / 思源宋体 / 可爱圆体 |
| 双语 | 简体中文 / English，应用与编辑器一起切换 |

## 主界面

顶部标题栏右侧是**导入**和**设置**；中间是作品网格，卡片 `⋮` 菜单可导出、重命名、分享、删除；右下角 `+` 新建作品。

## 编辑器

- 没有额外的红色标题栏，全部空间留给编辑器
- 右上角是应用的**返回 / 设置 / 保存**按钮，设置里可调整网页缩放（60%–160%）；已移除「保存到文件 / 另存为 / 打包作品」等菜单项
- 菜单栏中间显示作品名，改名会同步回主界面
- 插件页完整内置，返回键回到编辑器
- 主题色、字体、深色模式在编辑器内同样生效

## 设置

| 设置项 | 可选值 |
| --- | --- |
| 主题色 | 8 种预设色，或自定义任意颜色 |
| 深色模式 | 跟随系统 / 浅色 / 深色 |
| 字体 | 系统默认 / 思源黑体 / 思源宋体 / 可爱圆体 |
| 高对比度 | 开 / 关 |
| 语言 | 跟随系统 / 中文 / English |

## 导入与导出

- **从此设备导入**：选一个 `.sb3`，导入后自动打开，作品名取文件名
- **从 Scratch 导入**：填链接或 ID（如 `104`），通过 TurboWarp 中转获取；造型和声音仍从 Scratch CDN 加载，首次需要联网
- **保存**：编辑器右上角保存，写入应用私有目录
- **导出 / 分享**：卡片菜单导出到「下载」，或直接分享给微信 / QQ

## 安装

到 [发布页面](https://github.com/Toushou-114514/Turbowarp_Android/releases/latest) 下载 `turbowarp_android.apk` 安装即可。安装包约 14 MB；覆盖升级不会丢失作品。

## 常见问题

**白屏？** 首次启动要解压内置资源；一直白屏请更新 Android System WebView。

**Scratch 导入的角色空白？** 造型和声音从 CDN 在线加载，联网后恢复。

**导出失败？** Android 9 及以下需要存储权限。

## 已知限制

- 素材库、扩展、Scratch 导入作品的素材需要联网
- 不支持云同步、登录、在线发布
- 作品在应用私有目录，卸载会删除，请及时导出备份

## 开发者

不使用 Gradle，直接用 aapt2 → javac → d8 → zipalign → apksigner 打包，界面依赖 AndroidX AppCompat + Material Components 1.12（依赖已放在 `.deps/`）。

```sh
ANDROID_JAR=/path/to/android.jar D8JAR=/path/to/r8.jar bash build-native.sh
```

产物是 `build/turbowarp_android.apk`。源码在 `src/app/turbowarp/android/`，编辑器在 `assets/www/`，字体在 `assets/fonts/`。

## 致谢与许可

- 编辑器：[TurboWarp](https://turbowarp.org)，GPL-3.0
- 运行时：[Scratch](https://scratch.mit.edu)、scratch-gui、scratch-vm
- 非官方项目，与 Scratch 基金会、TurboWarp 团队无隶属关系

## 其它

- Toushou — https://github.com/Toushou-114514
- 仓库：https://github.com/Toushou-114514/Turbowarp_Android
