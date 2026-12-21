package music

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

private val editorSaver = listSaver<Song?, Any>(
    save = { row -> if (row == null) listOf(false) else listOf(true, row.id, row.title, row.artist, row.urls, row.favorite, row.playlist) },
    restore = { v -> if (v[0] == false) null else Song(v[1] as Long, v[2] as String, v[3] as String, v[4] as String, v[5] as Boolean, v[6] as String) }
)

@Composable
fun LibraryScreen(
    library: Library,
    incoming: String,
    initialProvider: String,
    savePreference: (String) -> Unit,
    requestPlayback: ((SongRequest, List<Link>, String) -> Unit)? = null,
    open: (List<Link>, String) -> Boolean
) {
    var preferred by rememberSaveable { mutableStateOf(initialProvider) }
    var query by rememberSaveable { mutableStateOf("") }
    var favorites by rememberSaveable { mutableStateOf(false) }
    var limit by remember { mutableStateOf(100) }
    var editing by rememberSaveable(stateSaver = editorSaver) { mutableStateOf<Song?>(if (incoming.isBlank()) null else Song(title="", artist="", urls=incoming)) }
    val songs by remember(query, favorites, limit) {
        library.search(query.trim(), favorites, limit)
    }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val colors = lightColorScheme(primary = Color(0xFF15634E), surface = Color(0xFFF7F9F5),
        background = Color(0xFFF7F9F5), secondaryContainer = Color(0xFFCDEEDC))
    MaterialTheme(colorScheme = colors) {
        Scaffold(snackbarHost = { SnackbarHost(snack) }) { insets ->
            LazyColumn(Modifier.padding(insets).fillMaxSize().imePadding(),
                contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("MusicRouter", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                        Button({ editing = Song(title="", artist="", urls="") }) { Text("＋ 添加") }
                    }
                }
                item {
                    OutlinedTextField(query, { query = it; limit = 100 }, Modifier.fillMaxWidth(),
                        singleLine = true, placeholder = { Text("搜索歌曲、歌手或歌单") })
                    if (requestPlayback != null) {
                        TextButton(onClick = { requestPlayback(SongRequest(query.trim()), emptyList(), preferred) }) {
                            Text(if (query.isBlank()) "按歌名点播" else "用音乐 App 搜索并播放")
                        }
                    }
                }
                item {
                    Text("首选来源", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (listOf("" to "按链接顺序") + Router.providers.map { it.id to it.label }).forEach { (id, name) ->
                            FilterChip(preferred == id, { preferred = id; savePreference(id) }, { Text(name) })
                        }
                    }
                }
                item {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("我的曲库", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                        FilterChip(favorites, { favorites = !favorites; limit = 100 }, { Text("只看收藏") })
                    }
                }
                if (songs.isEmpty()) item {
                    Text(if (query.isBlank() && !favorites) "添加第一首歌，粘贴一个或多个平台的单曲链接。" else "没有匹配的歌曲")
                }
                items(songs, key = { it.id }) { song ->
                    val links = remember(song.urls) { song.links() }
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Row {
                                Column(Modifier.weight(1f)) {
                                    Text(song.title, style = MaterialTheme.typography.titleMedium)
                                    Text(listOf(song.artist, song.playlist).filter { it.isNotBlank() }.joinToString(" · "))
                                }
                                TextButton({ scope.launch { library.toggle(song.id) } }) {
                                    Text(if (song.favorite) "取消收藏" else "收藏")
                                }
                            }
                            Text(links.joinToString(" / ") { Router.name(it.provider) }, style = MaterialTheme.typography.bodySmall)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                if (requestPlayback != null) {
                                    TextButton({ requestPlayback(SongRequest(song.title, song.artist), links, preferred) }) {
                                        Text("点播")
                                    }
                                }
                                TextButton({ editing = song }) { Text("编辑") }
                                FilledTonalButton({
                                    if (!open(links, preferred)) scope.launch { snack.showSnackbar("无法打开，请检查链接或客户端") }
                                }, enabled = links.isNotEmpty()) { Text("打开") }
                            }
                        }
                    }
                }
                if (songs.size == limit) item { TextButton({ limit += 100 }) { Text("加载更多") } }
            }
        }
        editing?.let { song ->
            key(song.id) { SongEditor(song, library) { editing = null } }
        }
    }
}

@Composable
private fun SongEditor(song: Song, library: Library, close: () -> Unit) {
    var title by rememberSaveable { mutableStateOf(song.title) }
    var artist by rememberSaveable { mutableStateOf(song.artist) }
    var playlist by rememberSaveable { mutableStateOf(song.playlist) }
    var urls by rememberSaveable { mutableStateOf(song.urls) }
    val links = remember(urls) { Router.parse(urls) }
    var deleting by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(onDismissRequest = { if (!saving) close() },
        title = { Text(if (deleting) "删除这首歌？" else if (song.id == 0L) "添加歌曲" else "编辑歌曲") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (deleting) Text(title) else {
                    OutlinedTextField(title, { title = it.take(150) }, label = { Text("歌名") }, singleLine = true)
                    OutlinedTextField(artist, { artist = it.take(150) }, label = { Text("歌手") }, singleLine = true)
                    OutlinedTextField(playlist, { playlist = it.take(80) }, label = { Text("歌单（选填）") }, singleLine = true)
                    OutlinedTextField(urls, { urls = it.take(8192) }, label = { Text("同一录音的单曲链接，每行一个") }, maxLines = 5)
                    Text(if (links.isEmpty()) "请粘贴完整 HTTPS 单曲链接，不支持短链接" else
                        "仅保存已识别来源 · " + links.joinToString { Router.name(it.provider) })
                    if (song.id != 0L) TextButton({ deleting = true }) { Text("删除歌曲", color = MaterialTheme.colorScheme.error) }
                }
                if (failed) Text("写入失败，请重试")
            }
        },
        confirmButton = {
            Button({
                saving = true
                scope.launch {
                    try {
                        val row = song.copy(title = title.trim(), artist = artist.trim(), playlist = playlist.trim(),
                            urls = links.joinToString("\n") { it.url })
                        if (deleting) library.remove(song)
                        else if (song.id == 0L) library.add(row) else library.update(row)
                        close()
                    } catch (e: CancellationException) { throw e }
                      catch (_: Exception) { saving = false; failed = true }
                }
            }, enabled = !saving && (deleting || (title.isNotBlank() && links.isNotEmpty()))) {
                Text(if (deleting) "确认删除" else "保存")
            }
        },
        dismissButton = { TextButton({ if (deleting) deleting = false else close() }, enabled = !saving) { Text("取消") } })
}
