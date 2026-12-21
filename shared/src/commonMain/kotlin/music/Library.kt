package music

import androidx.room.*
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.IO

@Entity(tableName = "songs", indices = [Index("title")])
data class Song(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String, val artist: String, val urls: String,
    val favorite: Boolean = false, val playlist: String = ""
) {
    fun links() = Router.parse(urls)
}

@Dao
interface Library {
    @Query("SELECT * FROM songs WHERE (instr(lower(title), lower(:q)) > 0 OR instr(lower(artist), lower(:q)) > 0 OR instr(lower(playlist), lower(:q)) > 0) AND (:favorites = 0 OR favorite = 1) ORDER BY id DESC LIMIT :max")
    fun search(q: String, favorites: Boolean = false, max: Int = 100): Flow<List<Song>>

    @Insert suspend fun add(song: Song): Long
    @Update suspend fun update(song: Song)
    @Delete suspend fun remove(song: Song)
    @Query("UPDATE songs SET favorite = NOT favorite WHERE id = :id")
    suspend fun toggle(id: Long)
}

@Database(entities = [Song::class], version = 1, exportSchema = false)
@ConstructedBy(MusicConstructor::class)
abstract class MusicDatabase : RoomDatabase() {
    abstract fun library(): Library
}

@Suppress("KotlinNoActualForExpect")
expect object MusicConstructor : RoomDatabaseConstructor<MusicDatabase> {
    override fun initialize(): MusicDatabase
}

fun RoomDatabase.Builder<MusicDatabase>.openLibrary() =
    setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.IO).build().library()
