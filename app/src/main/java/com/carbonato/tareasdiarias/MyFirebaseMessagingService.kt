package com.carbonato.tareasdiarias

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.carbonato.tareasdiarias.data.Tarea
import com.carbonato.tareasdiarias.data.TareaDatabase
import com.carbonato.tareasdiarias.data.TareaDao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MyFirebaseMessagingService : FirebaseMessagingService() {

    private val TAG = "FCM_TEST"

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Nuevo token generado: $token")
        enviarTokenAlServidor(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "Mensaje recibido!")

        val nombre = remoteMessage.data["nombre"] ?: return
        val horas = remoteMessage.data["horas"]?.toDoubleOrNull() ?: 0.0
        val firestoreId = remoteMessage.data["firestoreId"] ?: return
        val completada = horas > 0

        Log.d(TAG, "Tarea: $nombre, Horas: $horas, Completada: $completada, firestoreId: $firestoreId")

        mostrarNotificacion(
            titulo = "Nueva tarea: $nombre",
            mensaje = "Horas: $horas"
        )

        CoroutineScope(Dispatchers.IO).launch {
            val tareaDao: TareaDao = TareaDatabase.getDatabase(applicationContext).tareaDao()
            val tareaExistente = tareaDao.obtenerTareas().find { it.firestoreId == firestoreId }

            if (tareaExistente != null) {
                tareaDao.actualizarHoras(
                    firestoreId = tareaExistente.firestoreId,
                    hora = horas,
                    completada = completada
                )
            } else {
                val nuevaTarea = Tarea(
                    id = 0,
                    firestoreId = firestoreId,
                    nombre = nombre,
                    hora = horas,
                    completada = completada
                )
                tareaDao.insertarTarea(nuevaTarea)
            }
        }
    }

    private fun enviarTokenAlServidor(token: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = FirebaseFirestore.getInstance()
                val tokenData = hashMapOf("token" to token)
                db.collection("tokens").document(token).set(tokenData).await()
                Log.d(TAG, "Token guardado en Firestore")
            } catch (e: Exception) {
                Log.e(TAG, "Error guardando token en Firestore: ${e.message}")
            }
        }
    }

    private fun mostrarNotificacion(titulo: String, mensaje: String) {
        val channelId = "tareas_channel"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Notificaciones de tareas",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titulo)
            .setContentText(mensaje)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        NotificationManagerCompat.from(this).notify(System.currentTimeMillis().toInt(), builder.build())
    }

    companion object {
        fun obtenerToken(callback: (String?) -> Unit) {
            FirebaseMessaging.getInstance().token
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        callback(task.result)
                    } else {
                        callback(null)
                    }
                }
        }
    }
}
