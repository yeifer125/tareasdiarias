package com.carbonato.tareasdiarias.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.carbonato.tareasdiarias.data.Tarea
import com.carbonato.tareasdiarias.data.TareaDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class TareaViewModel(private val tareaDao: TareaDao) : ViewModel() {

    private val _tareas = MutableStateFlow<List<Tarea>>(emptyList())
    val tareas: StateFlow<List<Tarea>> = _tareas

    init {
        viewModelScope.launch {
            _tareas.value = tareaDao.obtenerTareas()
        }
    }

    fun agregarTarea(tarea: Tarea) {
        viewModelScope.launch {
            tareaDao.insertarTarea(tarea)
            // Agregar solo la nueva tarea a la lista actual
            _tareas.value = _tareas.value + tarea
        }
    }

    fun actualizarHoras(firestoreId: String, nuevasHoras: Double, completada: Boolean) {
        viewModelScope.launch {
            tareaDao.actualizarHoras(firestoreId, nuevasHoras, completada)
            // Actualizar solo la tarea correspondiente en la lista
            _tareas.value = _tareas.value.map { tarea ->
                if (tarea.firestoreId == firestoreId) {
                    tarea.copy(hora = nuevasHoras, completada = completada)
                } else tarea
            }
        }
    }

    fun actualizarListaDesdeFirestore(tareasFirestore: List<Tarea>) {
        viewModelScope.launch {
            _tareas.value = tareasFirestore
        }
    }
}
