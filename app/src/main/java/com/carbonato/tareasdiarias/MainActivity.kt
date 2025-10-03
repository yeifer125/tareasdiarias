package com.carbonato.tareasdiarias

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.carbonato.tareasdiarias.data.Tarea
import com.carbonato.tareasdiarias.data.TareaDatabase
import com.carbonato.tareasdiarias.viewmodel.TareaViewModel
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: TareaViewModel
    private val dbFirestore = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Inicializar Room y ViewModel
        val db = TareaDatabase.getDatabase(applicationContext)
        viewModel = TareaViewModel(db.tareaDao())

        // Suscribirse al topic "tareas" para recibir mensajes data-only
        FirebaseMessaging.getInstance().subscribeToTopic("tareas")
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d("FCM_TEST", "✅ Suscrito al topic 'tareas'")
                } else {
                    Log.e("FCM_TEST", "❌ Error al suscribirse al topic", task.exception)
                }
            }

        // Escuchar cambios de Firestore para sincronización
        dbFirestore.collection("tareas")
            .addSnapshotListener { snapshots, _ ->
                snapshots?.let { snap ->
                    val listaTareas = snap.documents.map { doc ->
                        val firestoreId = doc.id
                        val nombre = doc.getString("nombre") ?: ""
                        val hora = doc.getDouble("hora") ?: 0.0
                        val completada = doc.getBoolean("completada") ?: false
                        Tarea(
                            id = 0,
                            firestoreId = firestoreId,
                            nombre = nombre,
                            hora = hora,
                            completada = completada
                        )
                    }
                    viewModel.actualizarListaDesdeFirestore(listaTareas)
                }
            }

        // Configurar Compose
        setContent {
            MaterialTheme {
                TareaScreen(
                    viewModel = viewModel,
                    onActualizarHoras = { tarea, nuevasHoras ->
                        val completada = nuevasHoras > 0
                        viewModel.actualizarHoras(tarea.firestoreId, nuevasHoras, completada)

                        CoroutineScope(Dispatchers.IO).launch {
                            dbFirestore.collection("tareas")
                                .document(tarea.firestoreId)
                                .set(
                                    mapOf(
                                        "nombre" to tarea.nombre,
                                        "hora" to nuevasHoras,
                                        "completada" to completada
                                    )
                                )
                        }
                    },
                    onAgregarTarea = { nombre ->
                        val nuevaTarea = Tarea(nombre = nombre, hora = 0.0)
                        viewModel.agregarTarea(nuevaTarea)

                        CoroutineScope(Dispatchers.IO).launch {
                            dbFirestore.collection("tareas")
                                .document(nuevaTarea.firestoreId)
                                .set(
                                    mapOf(
                                        "nombre" to nuevaTarea.nombre,
                                        "hora" to nuevaTarea.hora,
                                        "completada" to nuevaTarea.completada
                                    )
                                )
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun TareaScreen(
    viewModel: TareaViewModel,
    onActualizarHoras: (Tarea, Double) -> Unit,
    onAgregarTarea: (String) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    val tareas by viewModel.tareas.collectAsState()

    // Total de horas completadas dinámico
    val totalHorasCompletadas by remember(tareas) {
        derivedStateOf {
            tareas.filter { it.completada }.sumOf { it.hora }
        }
    }

    // Ordenar tareas: primero activas (no completadas), luego completadas
    val tareasOrdenadas by remember(tareas) {
        derivedStateOf {
            tareas.sortedWith(compareBy({ it.completada }, { it.hora }))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre de la tarea") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(onClick = {
                if (nombre.isNotBlank()) {
                    onAgregarTarea(nombre)
                    nombre = ""
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Agregar tarea")
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Mostrar total de horas completadas
            Text(
                text = "Total de horas completadas: $totalHorasCompletadas",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(tareasOrdenadas) { tarea ->
            TareaItem(tarea, onActualizarHoras)
        }
    }
}


@Composable
fun TareaItem(tarea: Tarea, onActualizarHoras: (Tarea, Double) -> Unit) {
    var mostrarDialogo by remember { mutableStateOf(false) }
    var nuevasHoras by remember { mutableStateOf(tarea.hora.toString()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .background(if (tarea.completada) Color(0xFFD3FFD3) else Color.White)
        ) {
            Text(
                text = "Tarea: ${tarea.nombre}",
                style = MaterialTheme.typography.titleMedium,
                textDecoration = if (tarea.completada) TextDecoration.LineThrough else TextDecoration.None
            )
            Text(
                text = "Horas: ${tarea.hora}",
                style = MaterialTheme.typography.bodyMedium
            )

            if (tarea.completada) {
                Text("✅ Completada", color = Color.Green)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = { mostrarDialogo = true }) {
                Text("Editar horas")
            }
        }
    }

    if (mostrarDialogo) {
        AlertDialog(
            onDismissRequest = { mostrarDialogo = false },
            confirmButton = {
                Button(onClick = {
                    val horas = nuevasHoras.toDoubleOrNull()
                    if (horas != null && horas >= 0) {
                        onActualizarHoras(tarea, horas)
                        mostrarDialogo = false
                    }
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogo = false }) { Text("Cancelar") }
            },
            title = { Text("Editar horas") },
            text = {
                OutlinedTextField(
                    value = nuevasHoras,
                    onValueChange = { nuevasHoras = it },
                    label = { Text("Horas trabajadas") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        )
    }
}
