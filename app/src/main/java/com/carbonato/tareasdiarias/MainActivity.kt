package com.carbonato.tareasdiarias

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.room.Room
import com.carbonato.tareasdiarias.data.Tarea
import com.carbonato.tareasdiarias.data.TareaDatabase
import com.carbonato.tareasdiarias.viewmodel.TareaViewModel

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: TareaViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = Room.databaseBuilder(
            applicationContext,
            TareaDatabase::class.java,
            "tareas_db"
        ).build()

        viewModel = TareaViewModel(db.tareaDao())

        setContent {
            MaterialTheme {
                TareaScreen(viewModel)
            }
        }
    }
}

@Composable
fun TareaScreen(viewModel: TareaViewModel) {
    var nombre by remember { mutableStateOf("") }
    var hora by remember { mutableStateOf("") }
    var mostrarConfig by remember { mutableStateOf(false) }
    val tareas by viewModel.tareas.collectAsState()
    val precioPorHora by viewModel.precioPorHora.collectAsState()
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Button(onClick = { mostrarConfig = true }, modifier = Modifier.fillMaxWidth()) {
                Text("⚙ Configuración")
            }

            if (mostrarConfig) {
                ConfiguracionDialog(
                    precioActual = precioPorHora,
                    onGuardarPrecio = { viewModel.setPrecioPorHora(it) },
                    onEliminarTodas = { viewModel.eliminarTodasTareas() },
                    onImportar = { texto -> importarTareas(viewModel, texto) },
                    onCerrar = { mostrarConfig = false }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("Nombre de la tarea") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = hora,
                onValueChange = { hora = it },
                label = { Text("Horas") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(onClick = {
                val horasDouble = hora.toDoubleOrNull()
                if (nombre.isNotBlank() && horasDouble != null) {
                    viewModel.agregarTarea(nombre, horasDouble)
                    nombre = ""
                    hora = ""
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Agregar tarea")
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(onClick = {
                exportarTareas(context, tareas, viewModel.totalHoras(), viewModel.costoTotal())
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Exportar tareas")
            }
        }

        items(tareas) { tarea ->
            TareaItem(
                tarea = tarea,
                onEditar = { nuevoNombre, nuevasHoras ->
                    viewModel.editarTarea(tarea, nuevoNombre, nuevasHoras)
                }
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Total de horas: ${viewModel.totalHoras()}")
            Text("Costo total: ₡${viewModel.costoTotal()}")
        }
    }
}

@Composable
fun TareaItem(tarea: Tarea, onEditar: (String, Double) -> Unit) {
    var mostrarEditar by remember { mutableStateOf(false) }
    var nombre by remember { mutableStateOf(tarea.nombre) }
    var horas by remember { mutableStateOf(tarea.hora.toString()) }

    Card(
        modifier = Modifier
            .fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Tarea: ${tarea.nombre}", style = MaterialTheme.typography.titleMedium)
            Text(text = "Horas: ${tarea.hora}", style = MaterialTheme.typography.bodyMedium)

            Spacer(modifier = Modifier.height(8.dp))

            Button(onClick = { mostrarEditar = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Editar")
            }

            if (mostrarEditar) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = horas,
                    onValueChange = { horas = it },
                    label = { Text("Horas") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = {
                    val nuevasHoras = horas.toDoubleOrNull()
                    if (nombre.isNotBlank() && nuevasHoras != null) {
                        onEditar(nombre, nuevasHoras)
                        mostrarEditar = false
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("Guardar cambios")
                }
            }
        }
    }
}

@Composable
fun ConfiguracionDialog(
    precioActual: Double,
    onGuardarPrecio: (Double) -> Unit,
    onEliminarTodas: () -> Unit,
    onImportar: (String) -> Unit,
    onCerrar: () -> Unit
) {
    var precio by remember { mutableStateOf(precioActual.toString()) }
    var textoImportar by remember { mutableStateOf("") }
    var mostrarImportar by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Configuración") },
        text = {
            Column {
                OutlinedTextField(
                    value = precio,
                    onValueChange = { precio = it },
                    label = { Text("Precio por hora") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { onEliminarTodas() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Eliminar todas las tareas")
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { mostrarImportar = !mostrarImportar }, modifier = Modifier.fillMaxWidth()) {
                    Text("Importar tareas desde texto")
                }
                if (mostrarImportar) {
                    OutlinedTextField(
                        value = textoImportar,
                        onValueChange = { textoImportar = it },
                        label = { Text("Pega aquí tu texto") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        maxLines = 10
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = {
                        onImportar(textoImportar)
                        mostrarImportar = false
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Importar")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onGuardarPrecio(precio.toDoubleOrNull() ?: precioActual)
                onCerrar()
            }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            Button(onClick = onCerrar) {
                Text("Cancelar")
            }
        }
    )
}

// Exportar tareas como texto plano
fun exportarTareas(
    context: android.content.Context,
    tareas: List<Tarea>,
    totalHoras: Double,
    costoTotal: Double
) {
    val texto = StringBuilder()
    tareas.forEachIndexed { index, tarea ->
        texto.append("${index + 1}. ${tarea.nombre} - ${tarea.hora} horas\n")
    }
    texto.append("\nTotal de horas: $totalHoras")
    texto.append("\nCosto total: ₡$costoTotal")

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto.toString())
    }
    context.startActivity(Intent.createChooser(intent, "Compartir tareas"))
}

// Importar tareas desde texto plano, ambos formatos
fun importarTareas(viewModel: TareaViewModel, texto: String) {
    val lineas = texto.lines()
    lineas.forEach { linea ->
        val trimmed = linea.trim()
        if (trimmed.isNotEmpty()) {
            // Formato completo: "1. tarea - 2 horas"
            val regexCompleto = Regex("""\d+\.\s*(.+?)\s*-\s*([\d.]+)\s*horas""")
            val matchCompleto = regexCompleto.matchEntire(trimmed)
            if (matchCompleto != null) {
                val nombre = matchCompleto.groupValues[1]
                val horas = matchCompleto.groupValues[2].toDoubleOrNull() ?: 1.0
                viewModel.agregarTarea(nombre, horas)
            } else {
                // Formato simple: "1 tarea"
                val regexSimple = Regex("""\d+\s+(.+)""")
                val matchSimple = regexSimple.matchEntire(trimmed)
                if (matchSimple != null) {
                    val nombre = matchSimple.groupValues[1]
                    viewModel.agregarTarea(nombre, 0.0)// horas por defecto
                }
            }
        }
    }
}
