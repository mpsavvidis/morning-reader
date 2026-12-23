package gr.morningreader.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Μία γραμμή ανά αρθρογράφο και σελίδα: το πιο πρόσφατο άρθρο του. */
@Entity(tableName = "entries", primaryKeys = ["sourceId", "author"])
data class Entry(
    val sourceId: String,
    val author: String,
    val position: Int,
    val sourceName: String,
    val home: String,
    /** Σελίδα που ανοίγει όταν δεν υπάρχει άρθρο. */
    val page: String?,
    val viaGoogleNews: Boolean,
    val title: String?,
    val url: String?,
    val publishedAt: Long?,
    /** Πότε διαβάστηκε η πηγή. */
    val collectedAt: Long,
)

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries ORDER BY position")
    fun observe(): Flow<List<Entry>>

    @Query("SELECT * FROM entries")
    suspend fun all(): List<Entry>

    @Insert
    suspend fun insert(entries: List<Entry>)

    @Query("DELETE FROM entries")
    suspend fun clear()

    @Transaction
    suspend fun replace(entries: List<Entry>) {
        clear()
        insert(entries)
    }
}

@Database(entities = [Entry::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun entries(): EntryDao
}
