package com.carbonato.tareasdiarias.data

import androidx.room.*

@Dao
interface TareaDao {

    @Query("UPDATE tareas SET hora = :hora, completada = :completada WHERE firestoreId = :firestoreId")
    suspend fun actualizarHoras(firestoreId: String, hora: Double, completada: Boolean)

    @Query("SELECT * FROM tareas")
    suspend fun obtenerTareas(): List<Tarea>

    @Insert
    suspend fun insertarTarea(tarea: Tarea)

    @Update
    suspend fun actualizarTarea(tarea: Tarea)

    @Delete
    suspend fun eliminarTarea(tarea: Tarea)

    @Query("DELETE FROM tareas")
    suspend fun eliminarTodasTareas()
}
