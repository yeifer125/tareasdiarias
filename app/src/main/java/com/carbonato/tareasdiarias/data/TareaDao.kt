package com.carbonato.tareasdiarias.data

import androidx.room.*

@Dao
interface TareaDao {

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
