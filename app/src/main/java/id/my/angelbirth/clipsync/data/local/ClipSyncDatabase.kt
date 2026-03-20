package id.my.angelbirth.clipsync.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ClipboardItem::class], version = 1, exportSchema = false)
abstract class ClipSyncDatabase : RoomDatabase() {
    abstract fun clipboardDao(): ClipboardDao

    companion object {
        @Volatile
        private var INSTANCE: ClipSyncDatabase? = null

        fun getDatabase(context: Context): ClipSyncDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ClipSyncDatabase::class.java,
                    "clipsync_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
