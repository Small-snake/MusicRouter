package dev.musicrouter

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.room.Room
import music.*

class MusicApp : Application() {
    val library by lazy { Room.databaseBuilder<MusicDatabase>(this, "music.db").openLibrary() }
    val preferences by lazy { getSharedPreferences("routing", MODE_PRIVATE) }
}

internal val packages = mapOf(
    "spotify" to "com.spotify.music", "apple" to "com.apple.android.music",
    "qq" to "com.tencent.qqmusic", "netease" to "com.netease.cloudmusic",
    "youtube" to "com.google.android.apps.youtube.music"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as MusicApp
        val incoming = if (savedInstanceState == null && intent.action == Intent.ACTION_SEND)
            intent.getStringExtra(Intent.EXTRA_TEXT)?.take(8192).orEmpty() else ""
        setContent {
            LibraryScreen(app.library, incoming, app.preferences.getString("preferred", "").orEmpty(),
                { app.preferences.edit().putString("preferred", it).apply() }, ::showPlayback, ::launchSong)
        }
    }

    private fun showPlayback(request: SongRequest, links: List<Link>, preferred: String) {
        PlaybackDialog(this, ::launchSong).show(request, links, preferred)
    }

    private fun launchSong(links: List<Link>, preferred: String): Boolean {
        fun view(link: Link) = Intent(Intent.ACTION_VIEW, Uri.parse(link.url))
        val installed = Router.choose(links, preferred) { id ->
            val pkg = packages[id]
            pkg != null && view(links.first { it.provider == id }).setPackage(pkg)
                .resolveActivity(packageManager) != null
        }
        val target = installed ?: Router.choose(links, preferred) { true } ?: return false
        return try {
            startActivity(view(target).apply { installed?.let { setPackage(packages[it.provider]) } })
            true
        } catch (_: android.content.ActivityNotFoundException) { false }
          catch (_: SecurityException) { false }
    }
}
