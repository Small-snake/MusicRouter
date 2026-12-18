package music

import androidx.compose.ui.window.*
import androidx.room.Room
import java.awt.Desktop
import java.io.File
import java.net.URI
import java.util.prefs.Preferences

fun main() {
    val folder = File(System.getProperty("user.home"), ".musicrouter").apply { mkdirs() }
    val library = Room.databaseBuilder<MusicDatabase>(File(folder, "library.db").absolutePath).openLibrary()
    val prefs = Preferences.userRoot().node("dev/musicrouter")
    application {
        Window(onCloseRequest = ::exitApplication, title = "MusicRouter") {
            LibraryScreen(library, "", prefs.get("preferred", ""), { prefs.put("preferred", it) }) { links, preferred ->
                Router.choose(links, preferred) { true }?.let {
                    runCatching { Desktop.getDesktop().browse(URI(it.url)) }.isSuccess
                } ?: false
            }
        }
    }
}
