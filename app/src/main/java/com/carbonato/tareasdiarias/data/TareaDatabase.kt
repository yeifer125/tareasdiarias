package com.carbonato.tareasdiarias.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [Tarea::class], version = 1)
abstract class TareaDatabase : RoomDatabase() {
    abstract fun tareaDao(): TareaDao
}
