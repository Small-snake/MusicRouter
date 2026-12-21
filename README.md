# MusicRouter

四端共享的本地音乐链接管理器。Android 接收文字分享，所有平台都能手动粘贴单曲链接。音频由目标应用或网页处理，无需在本项目配置音乐服务密钥。

## Android 0.2 试用

点击「按歌名点播」，填写歌名和歌手。也可以先在曲库输入关键词，或点已保存歌曲的「点播」。只有检测到系统点播入口的客户端才会显示点播按钮。选择后仅向这一个客户端发出 MEDIA_PLAY_FROM_SEARCH 请求。由目标应用选曲，可能出现同名、现场版、会员提示或仅显示搜索页。需要特定版本时可点「打开原链接」。没有可用入口时可复制搜索词。

AppFunctions 新增 listPlaybackTargets()，只列出识别到系统点播入口的应用名。应用是否安装属于设备信息，请仅向信任的调用方授权。此版本不使用通知读取权限、无障碍或第三方 SDK 密钥。

## 第一次使用

1. 从音乐客户端复制完整 HTTPS 单曲链接，或在 Android 分享菜单中选 MusicRouter。
2. 输入歌名，可选填歌手与一个歌单标签。把同一录音的不同平台链接分行粘贴，核对识别结果后保存。现场版、录音室版请分开保存。
3. 在曲库顶部选首选来源。搜索歌名、歌手、歌单，或只看收藏。点击打开。
4. Android 优先使用能处理链接的已安装客户端，均不可用时交给系统。桌面和 iOS 交给系统 URL 处理器。返回应用后可以编辑链接或更改首选来源。

目前支持 Spotify track、Apple Music song 或 album 带 i 参数、QQ 音乐 songDetail、网易云 song、YouTube Music watch。暂不解析短链，不联网补全歌名，不检查会员、地区或版权，不保证跳转后自动播放。各设备本地保存，未实现云同步。

## 开发环境

使用 JDK 17、Gradle 9.3.1 和 Android SDK 37。仓库暂未提交 Gradle Wrapper，可以用已安装的 Gradle 生成。

```sh
gradle wrapper --gradle-version 9.3.1
./gradlew :shared:desktopTest :desktopApp:compileKotlin
./gradlew :androidApp:assembleDebug
./gradlew :desktopApp:run
```

Windows 使用 gradlew.bat。Android APK 位于 androidApp/build/outputs/apk/debug/。持续集成构建成功时可在 Actions 的 Verify 页面下载 MusicRouter-debug。

Apple Silicon Mac 需要 Xcode、XcodeGen、Gradle。运行下列命令生成 iOS 工程，用 Xcode 选择模拟器运行。确保 Xcode 的脚本环境能找到 gradle，真机另外配置签名团队。

```sh
cd iosApp
xcodegen generate
open MusicRouter.xcodeproj
```

## Android AppFunctions

Android 16+ 上通过有权限的调用方使用 searchMusic(query) 与 resolvePlayback(query)。仅查询本地记录和候选来源，不对外返回链接，不调用第三方播放 SDK。安装后检查索引。

```sh
adb shell cmd app_function list-app-functions --package dev.musicrouter
```

详见 [架构与验收](docs/architecture.md)。
