package id.my.angelbirth.clipsync.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ClipboardDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ClipboardItem)

    @Query("SELECT * FROM clipboard_history ORDER BY timestamp DESC")
    fun getAllItems(): Flow<List<ClipboardItem>>

    @Delete
    suspend fun delete(item: ClipboardItem)

    @Query("DELETE FROM clipboard_history")
    suspend fun deleteAll()
}
