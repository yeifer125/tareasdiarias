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

    private val _precioPorHora = MutableStateFlow(1400.0) // valor inicial por defecto en colones
    val precioPorHora: StateFlow<Double> = _precioPorHora

    init {
        viewModelScope.launch {
            _tareas.value = tareaDao.obtenerTareas()
        }
    }

    fun agregarTarea(nombre: String, hora: Double) {
        val nuevaTarea = Tarea(nombre = nombre, hora = hora)
        viewModelScope.launch {
            tareaDao.insertarTarea(nuevaTarea)
            _tareas.value = tareaDao.obtenerTareas()
        }
    }

    fun editarTarea(tarea: Tarea, nuevoNombre: String, nuevasHoras: Double) {
        val tareaEditada = tarea.copy(nombre = nuevoNombre, hora = nuevasHoras)
        viewModelScope.launch {
            tareaDao.actualizarTarea(tareaEditada)
            _tareas.value = tareaDao.obtenerTareas()
        }
    }

    fun eliminarTarea(tarea: Tarea) {
        viewModelScope.launch {
            tareaDao.eliminarTarea(tarea)
            _tareas.value = tareaDao.obtenerTareas()
        }
    }

    fun eliminarTodasTareas() {
        viewModelScope.launch {
            tareaDao.eliminarTodasTareas()
            _tareas.value = emptyList()
        }
    }

    fun setPrecioPorHora(precio: Double) {
        _precioPorHora.value = precio
    }

    fun totalHoras(): Double {
        return _tareas.value.sumOf { it.hora }
    }

    fun costoTotal(): Double {
        return totalHoras() * _precioPorHora.value
    }
}
