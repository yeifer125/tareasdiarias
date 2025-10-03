package com.carbonato.tareasdiarias.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TareaRepository private constructor(private val tareaDao: TareaDao) {

    private val dbFirestore = FirebaseFirestore.getInstance()

    fun agregarOActualizarTarea(tarea: Tarea) {
        CoroutineScope(Dispatchers.IO).launch {
            // Guardar en Room
            tareaDao.insertarTarea(tarea)

            // Guardar en Firestore
            dbFirestore.collection("tareas")
                .document(tarea.id.toString())
                .set(
                    mapOf(
                        "id" to tarea.id,
                        "nombre" to tarea.nombre,
                        "hora" to tarea.hora,
                        "completada" to tarea.completada
                    )
                )
        }
    }

    companion object {
        @Volatile
        private var INSTANCE: TareaRepository? = null

        fun getInstance(tareaDao: TareaDao) =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: TareaRepository(tareaDao).also { INSTANCE = it }
            }
    }
}
