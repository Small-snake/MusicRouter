# MusicRouter 0.1 设计与验收

## 决策

Android 优先，iOS 使用 SwiftUI 宿主，macOS 和 Windows 共用 JVM Desktop 宿主。相比先写原生再迁移，KMP 使链接校验与数据操作可以共用测试。相比四套原生 UI，共享 Compose 让个人维护成本更低。系统分享、包可见性和 URL 分发仍由平台负责。

```mermaid
flowchart TD
    Share[Android 分享] --> UI[LibraryScreen]
    Hosts[桌面与 iOS 宿主] --> UI
    UI --> DB[Library DAO]
    AF[Android AppFunctions] --> DB
    AF --> R[Registry]
    UI --> R
    R --> Choice[候选来源]
    Choice --> Host[由前台宿主发起跳转]
```

## 约束

- Router.kt 的 Registry 仅处理本地文本。注册新来源需要唯一 id、展示名、严格的 HTTPS 单曲模式和正反测试。Android 需同步增加包名与 queries。保留录音级 ID，避免把不同版本按歌名合并。
- Library.kt 使用 Room 与 bundled SQLite。每条记录保存按顺序去重的链接，一条记录一个歌单标签。下一版需要多歌单时拆成 song、playlist、playlist_item 和 link，以事务迁移，保留原始 ID。
- UI 读取 Flow，切换关键词时取消旧订阅。列表按批显示，模糊查询仍会扫描曲库。用 1 万条数据测查询和滚动，再决定是否引入全文索引。初定本地路由 P95 小于 100 ms，尚无实测值。
- AppFunctions 由 KSP 生成，冷启动直接访问 Application 的惰性数据库。最多返回 10 条搜索结果。来源建议不检查客户端安装和订阅。UI 的实际目标可能因安装情况而改变。
- 获得平台许可后再增加按能力划分的查询、播放、状态适配器。QQ QPlay AIDL、Spotify App Remote 单独验证。区分链接已分发、用户需操作、已确认播放。发生超时不得自动串行启动多个应用。

## 手工验收

1. 拒绝伪造域名、专辑和不支持的短链。确认允许链接只保留曲目标识。
2. 为同一标题保存两个录音版本，重启后分别搜索、收藏、编辑、取消删除并确认删除。
3. 同一首歌添加两个来源，验证首选客户端已安装、未安装、无浏览器、网页回退。记录机型、系统、应用版本、实际页面及是否自动播放。
4. API 36+ 检查索引和冷启动搜索。空输入、无匹配、多版本均不得触发播放。旧系统只测试常规入口。
5. macOS、Windows 验证默认浏览器、键盘及窗口缩放。iOS 验证模拟器、链接分发、键盘和沙盒持久化。

参考 [AppFunctions](https://developer.android.com/ai/appfunctions/add-appfunctions) · [Room KMP](https://developer.android.com/kotlin/multiplatform/room) · [QPlay](https://github.com/tencentmusic/QQMusic_Innovation_QPlay_AIDL_OpenID_Demo) · [Spotify 开发政策](https://developer.spotify.com/business/documentation/policy)。

## 0.2 系统点播验证

PlaybackDialog 在用户点击时查询包白名单中能处理标准搜索播放动作的导出 Activity，检查所需权限，再向用户选定的包发送歌名和可选歌手。没有匹配时保留原始链接与手动复制。查询只读取 Android 本地包管理器，不会联网探测。Registry.destinations 保持来源顺序，链接可用和支持点播是两个独立维度。

用同一组歌曲分别测试空曲库点播与已收藏歌曲点播，记录客户端版本、冷启动、是否出现按钮、是否直接播放、实际歌名及版本、会员提示。无处理器和点播异常不得自动打开其他应用。旋转后如点播弹窗关闭，请重新点播。官方协议见 [Android Common intents](https://developer.android.com/guide/components/intents-common#PlaySearch)。
