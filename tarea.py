import tkinter as tk
from tkinter import messagebox
import firebase_admin
from firebase_admin import credentials, messaging
import os

# ---------------- Inicializar Firebase ----------------
cred = credentials.Certificate("key.json")  # Tu JSON de Firebase
if not firebase_admin._apps:
    firebase_admin.initialize_app(cred)

LOG_FILE = "tareas_enviadas.log"

# ---------------- Función para enviar tarea ----------------
def enviar_tarea(nombre: str, horas: float):
    """
    Envía un mensaje 'data-only' a todos los dispositivos suscritos al topic 'tareas'.
    Garantiza que la app Android reciba la tarea aunque esté cerrada.
    Se configura TTL de 28 días (máximo).
    Además, guarda un log de todas las tareas enviadas.
    """
    mensaje = messaging.Message(
        data={
            "nombre": nombre,
            "horas": str(horas)
        },
        topic="tareas",
        android=messaging.AndroidConfig(
            ttl=2419200  # 28 días en segundos
        )
    )

    try:
        response = messaging.send(mensaje)
        print(f"Tarea enviada: {nombre}, horas: {horas}")
        print("ID del mensaje:", response)

        # Guardar en archivo de log
        with open(LOG_FILE, "a", encoding="utf-8") as log:
            log.write(f"Tarea: {nombre}, Horas: {horas}, ID: {response}\n")

        messagebox.showinfo("Éxito", f"Tarea enviada: {nombre}")
    except Exception as e:
        print("Error enviando la tarea:", e)
        messagebox.showerror("Error", f"No se pudo enviar la tarea: {e}")

# ---------------- Función para enviar notificación ----------------
def enviar_notificacion_simple():
    """
    Envía una notificación sencilla al topic 'tareas' sin datos adicionales.
    """
    mensaje = messaging.Message(
        notification=messaging.Notification(
            title="Tarea nueva agregada",
            body="Se ha agregado una nueva tarea."
        ),
        topic="tareas",
        android=messaging.AndroidConfig(
            ttl=2419200  # 28 días en segundos
        )
    )

    try:
        response = messaging.send(mensaje)
        print("Notificación enviada correctamente. ID:", response)
        messagebox.showinfo("Notificación", "Notificación enviada correctamente.")
    except Exception as e:
        print("Error enviando la notificación:", e)
        messagebox.showerror("Error", f"No se pudo enviar la notificación: {e}")

# ---------------- Función para mostrar historial ----------------
def mostrar_historial():
    if not os.path.exists(LOG_FILE):
        messagebox.showinfo("Historial", "No hay tareas enviadas todavía.")
        return

    ventana_historial = tk.Toplevel()
    ventana_historial.title("Historial de Tareas")
    ventana_historial.geometry("400x300")

    text_area = tk.Text(ventana_historial, wrap="word")
    text_area.pack(expand=True, fill="both")

    with open(LOG_FILE, "r", encoding="utf-8") as log:
        contenido = log.read()
        text_area.insert("1.0", contenido)

    text_area.config(state="disabled")  # Solo lectura

# ---------------- Interfaz con Tkinter ----------------
def crear_ventana():
    ventana = tk.Tk()
    ventana.title("Enviar Tarea FCM")
    ventana.geometry("340x340")

    # Labels y Entrys
    tk.Label(ventana, text="Nombre de la tarea").pack(pady=5)
    entry_nombre = tk.Entry(ventana, width=30)
    entry_nombre.pack(pady=5)

    tk.Label(ventana, text="Horas").pack(pady=5)
    entry_horas = tk.Entry(ventana, width=30)
    entry_horas.pack(pady=5)

    # Botón para enviar tarea
    def on_enviar():
        nombre = entry_nombre.get().strip()
        horas_text = entry_horas.get().strip()
        try:
            horas = float(horas_text)
        except ValueError:
            messagebox.showerror("Error", "Horas debe ser un número")
            return

        if not nombre:
            messagebox.showerror("Error", "Debes ingresar un nombre de tarea")
            return

        enviar_tarea(nombre, horas)

    tk.Button(ventana, text="Enviar tarea", command=on_enviar, bg="#03DAC5").pack(pady=10)

    # Botón para enviar solo notificación
    tk.Button(ventana, text="Enviar notificación", command=enviar_notificacion_simple, bg="#2196F3", fg="white").pack(pady=10)

    # Botón para ver historial
    tk.Button(ventana, text="Ver historial", command=mostrar_historial, bg="#FFB300").pack(pady=5)

    ventana.mainloop()

# ---------------- Ejecutar ----------------
if __name__ == "__main__":
    crear_ventana()
