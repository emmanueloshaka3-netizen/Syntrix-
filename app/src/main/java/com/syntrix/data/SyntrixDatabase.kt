package com.syntrix.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [ProjectEntity::class], version = 1, exportSchema = false)
abstract class SyntrixDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao

    companion object {
        fun create(context: Context): SyntrixDatabase =
            Room.databaseBuilder(context.applicationContext, SyntrixDatabase::class.java, "syntrix.db")
                .build()
    }
}
