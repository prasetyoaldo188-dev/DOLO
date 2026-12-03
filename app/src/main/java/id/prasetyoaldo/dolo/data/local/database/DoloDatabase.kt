package id.prasetyoaldo.dolo.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [DownloadHistoryEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(MediaTypeConverter::class)
abstract class DoloDatabase : RoomDatabase() {
    abstract fun downloadHistoryDao(): DownloadHistoryDao

    companion object {
        const val DATABASE_NAME = "dolo_local.db"

        fun create(
            context: Context,
            name: String = DATABASE_NAME,
        ): DoloDatabase = Room.databaseBuilder(
            context.applicationContext,
            DoloDatabase::class.java,
            name,
        ).build()
    }
}
