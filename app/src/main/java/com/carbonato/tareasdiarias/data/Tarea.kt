package com.carbonato.tareasdiarias.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "tareas")
data class Tarea(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,                     // Para Room
    val firestoreId: String = UUID.randomUUID().toString(),  // Para Firestore
    val nombre: String,
    val hora: Double,
    val completada: Boolean = false
)
