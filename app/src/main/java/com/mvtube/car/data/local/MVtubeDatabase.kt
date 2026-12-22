package com.mvtube.car.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [HistoryEntity::class, FavoriteEntity::class, FavoriteChannelEntity::class],
    version = 2,
    exportSchema = false
)
abstract class MVtubeDatabase : RoomDatabase() {
    abstract fun dao(): MVtubeDao

    companion object {
        @Volatile
        private var INSTANCE: MVtubeDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `favorite_channels` (
                        `channelUrl` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `avatarUrl` TEXT NOT NULL,
                        `subscriberCount` INTEGER NOT NULL,
                        `savedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`channelUrl`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): MVtubeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MVtubeDatabase::class.java,
                    "mvtube_car.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
