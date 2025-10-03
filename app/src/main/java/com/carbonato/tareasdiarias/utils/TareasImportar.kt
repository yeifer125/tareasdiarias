package com.carbonato.tareasdiarias.utils

import com.carbonato.tareasdiarias.data.Tarea
import com.carbonato.tareasdiarias.viewmodel.TareaViewModel

object TareasImportar {

    /**
     * Recibe un texto plano exportado y agrega las tareas al ViewModel
     * Cada línea debe tener el formato: "1. Nombre - X horas"
     */
    fun importarDesdeTexto(texto: String, viewModel: TareaViewModel) {
        val lineas = texto.lines()
        val listaTareas = mutableListOf<Tarea>()

        for (linea in lineas) {
            val regex = Regex("""\d+\.\s(.+)\s-\s([\d.]+)\shoras""")
            val match = regex.find(linea)
            if (match != null) {
                val nombre = match.groupValues[1].trim()
                val horas = match.groupValues[2].toDoubleOrNull() ?: 0.0

                if (nombre.isNotBlank() && horas > 0) {
                    val tarea = Tarea(
                        id = 0, // Room autogenerará el ID
                        nombre = nombre,
                        hora = horas,
                        completada = false
                        // firestoreId se generará automáticamente
                    )
                    listaTareas.add(tarea)
                }
            }
        }

        if (listaTareas.isNotEmpty()) {
            viewModel.actualizarListaDesdeFirestore(listaTareas)
        }
    }
}
