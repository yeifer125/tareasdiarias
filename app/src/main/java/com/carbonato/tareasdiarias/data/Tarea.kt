package com.carbonato.tareasdiarias.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tareas")
data class Tarea(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nombre: String,
    val hora: Double // Cambié a Double para facilitar cálculos
)
