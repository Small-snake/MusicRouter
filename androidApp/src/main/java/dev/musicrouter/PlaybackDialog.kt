package dev.musicrouter

import android.app.Activity
import android.app.AlertDialog
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.widget.*
import music.*

internal fun searchIntent(id: String, song: SongRequest): Intent =
    Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
        setPackage(packages.getValue(id))
        putExtra(MediaStore.EXTRA_MEDIA_FOCUS, MediaStore.Audio.Media.ENTRY_CONTENT_TYPE)
        putExtra(SearchManager.QUERY, song.query)
        putExtra(MediaStore.EXTRA_MEDIA_TITLE, song.title.trim())
        if (song.artist.isNotBlank()) putExtra(MediaStore.EXTRA_MEDIA_ARTIST, song.artist.trim())
    }

internal fun Context.searchTargets(song: SongRequest): Set<String> =
    packages.keys.filterTo(mutableSetOf()) { id ->
        val resolved = packageManager.resolveActivity(searchIntent(id, song),
            android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
        resolved != null && resolved.exported && resolved.packageName == packages[id] &&
            (resolved.permission == null || checkSelfPermission(resolved.permission) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED)
    }

internal class PlaybackDialog(
    private val activity: Activity,
    private val open: (List<Link>, String) -> Boolean
) {
    private fun notify(text: String) = Toast.makeText(activity, text, Toast.LENGTH_LONG).show()

    fun show(request: SongRequest, links: List<Link>, preferred: String) {
        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            val padding = (20 * resources.displayMetrics.density).toInt()
            setPadding(padding, padding / 2, padding, padding)
        }
        val dialog = AlertDialog.Builder(activity).setTitle("选择点播来源")
            .setView(ScrollView(activity).apply { addView(content) })
            .setNegativeButton("关闭", null).create()
        fun label(value: String) = content.addView(TextView(activity).apply { text = value })
        fun field(name: String, value: String) = EditText(activity).apply {
            hint = name
            setSingleLine()
            setText(value)
            content.addView(this)
        }
        val title = field("歌名", request.title)
        val artist = field("歌手（选填）", request.artist)
        label("点播会请求目标应用搜索并播放，可能匹配到其他版本。原链接始终指向保存的曲目。")
        val targets = activity.searchTargets(request)
        val routes = Router.destinations(links, preferred, targets)
        if (targets.isEmpty()) label("未检测到支持系统点播的应用。可复制关键词到音乐应用搜索。")
        fun readSong(): SongRequest? {
            if (title.text.isBlank()) {
                title.error = "请输入歌名"
                title.requestFocus()
                return null
            }
            return SongRequest(title.text.toString().trim(), artist.text.toString().trim())
        }
        fun action(name: String, runAction: () -> Boolean) {
            content.addView(Button(activity).apply {
                text = name
                isAllCaps = false
                setOnClickListener { if (runAction()) dialog.dismiss() }
            })
        }
        routes.forEach { route ->
            if (route.acceptsSearch) action("用 ${route.label} 点播") {
                val song = readSong() ?: return@action false
                try {
                    activity.startActivity(searchIntent(route.id, song))
                    true
                } catch (_: ActivityNotFoundException) {
                    notify("客户端已不可用，请选择其他来源")
                    false
                } catch (_: SecurityException) {
                    notify("客户端拒绝点播，请使用原链接")
                    false
                }
            }
            route.link?.let { link ->
                action("打开 ${route.label} 原链接") {
                    open(listOf(link), route.id).also { if (!it) notify("无法打开链接") }
                }
            }
        }
        action("复制搜索词") {
            val song = readSong() ?: return@action false
            activity.getSystemService(android.content.ClipboardManager::class.java)
                .setPrimaryClip(android.content.ClipData.newPlainText("歌曲", song.query))
            notify("已复制搜索词")
            true
        }
        val missing = routes.filterNot { it.acceptsSearch }.joinToString("、") { it.label }
        if (missing.isNotEmpty()) label("未检测到点播入口（可能未安装） · $missing")
        dialog.show()
    }
}
