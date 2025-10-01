package com.carbonato.tareasdiarias.utils

import com.carbonato.tareasdiarias.data.Tarea
import com.carbonato.tareasdiarias.viewmodel.TareaViewModel

object TareasImportar {

    /**
     * Recibe un texto plano exportado y agrega las tareas al ViewModel
     */
    fun importarDesdeTexto(texto: String, viewModel: TareaViewModel) {
        val lineas = texto.lines()
        for (linea in lineas) {
            // Buscamos líneas que tengan el formato: "1. Nombre - X horas"
            val regex = Regex("""\d+\.\s(.+)\s-\s([\d.]+)\shoras""")
            val match = regex.find(linea)
            if (match != null) {
                val nombre = match.groupValues[1].trim()
                val horas = match.groupValues[2].toDoubleOrNull() ?: 0.0
                if (nombre.isNotBlank() && horas > 0) {
                    viewModel.agregarTarea(nombre, horas)
                }
            }
        }
    }
}
