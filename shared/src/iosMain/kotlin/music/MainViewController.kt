package music

import androidx.compose.ui.window.ComposeUIViewController
import androidx.room.Room
import platform.Foundation.*
import platform.UIKit.*

fun MainViewController(): UIViewController {
    val path = NSHomeDirectory() + "/Library/music.db"
    val library = Room.databaseBuilder<MusicDatabase>(name = path).openLibrary()
    val prefs = NSUserDefaults.standardUserDefaults
    return ComposeUIViewController {
        LibraryScreen(library, "", prefs.stringForKey("preferred").orEmpty(),
            { prefs.setObject(it, forKey = "preferred") }) { links, preferred ->
            Router.choose(links, preferred) { true }?.let { link ->
                NSURL.URLWithString(link.url)?.let { url ->
                    UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
                    true
                }
            } ?: false
        }
    }
}
