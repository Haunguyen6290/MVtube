package com.mvtube.car.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HistoryEntity::class, FavoriteEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MVtubeDatabase : RoomDatabase() {
    abstract fun dao(): MVtubeDao

    companion object {
        @Volatile
        private var INSTANCE: MVtubeDatabase? = null

        fun getInstance(context: Context): MVtubeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MVtubeDatabase::class.java,
                    "mvtube_car.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
