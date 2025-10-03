import sys
import uuid
from PyQt6 import QtWidgets, QtCore, QtGui
from PyQt6.QtWidgets import QTableWidgetItem, QMessageBox, QCheckBox, QGraphicsDropShadowEffect
from PyQt6.QtCore import QEasingCurve, QPropertyAnimation, QTimer
import firebase_admin
from firebase_admin import credentials, messaging, firestore

# ---------------- Inicializar Firebase ----------------
cred = credentials.Certificate("key.json")
if not firebase_admin._apps:
    firebase_admin.initialize_app(cred)

db = firestore.client()
LOG_FILE = "tareas_enviadas.log"

class TareasUltraPremiumApp(QtWidgets.QWidget):
    def __init__(self):
        super().__init__()
        self.setWindowTitle("📋 Gestión de Tareas FCM - Ultra Premium")
        self.setGeometry(100, 100, 850, 750)
        self.setStyleSheet("background-color: #F2F5F7; font-family: Verdana; font-size: 11pt;")
        self._suspend_item_changed = False  # 👈 evita bucles al actualizar desde código

        self.initUI()
        self.actualizar_pantalla_tareas(animated=True)

    def initUI(self):
        layout = QtWidgets.QVBoxLayout(self)
        layout.setSpacing(15)

        # Entradas
        form_layout = QtWidgets.QFormLayout()
        self.entry_nombre = QtWidgets.QLineEdit()
        self.entry_horas = QtWidgets.QLineEdit()
        form_layout.addRow("Nombre de la tarea:", self.entry_nombre)
        form_layout.addRow("Horas:", self.entry_horas)
        layout.addLayout(form_layout)

        # Botones
        btn_layout = QtWidgets.QHBoxLayout()
        self.btn_enviar = self.crear_boton_gradiente("➕ Enviar tarea", "#42A5F5", "#1E88E5", self.on_enviar)
        self.btn_actualizar = self.crear_boton_gradiente("🔄 Actualizar lista", "#66BB6A", "#43A047", lambda: self.actualizar_pantalla_tareas(animated=True))
        self.btn_historial = self.crear_boton_gradiente("📜 Ver historial", "#FFCA28", "#FFA000", self.mostrar_historial)
        self.btn_borrar = self.crear_boton_gradiente("🗑️ Borrar tareas", "#EF5350", "#E53935", self.vaciar_firestore)
        for btn in [self.btn_enviar, self.btn_actualizar, self.btn_historial, self.btn_borrar]:
            btn_layout.addWidget(btn)
        layout.addLayout(btn_layout)

        # Resumen
        self.label_resumen = QtWidgets.QLabel()
        self.label_resumen.setStyleSheet("""
            background-color: #E1F5FE; color: #01579B; padding: 12px; border-radius: 15px;
            border: 1px solid #B3E5FC; font-weight: bold;
        """)
        layout.addWidget(self.label_resumen)

        # Tabla
        self.table = QtWidgets.QTableWidget()
        self.table.setColumnCount(4)
        self.table.setHorizontalHeaderLabels(["Nombre", "Horas", "Estado", "Completada"])
        self.table.horizontalHeader().setStretchLastSection(True)
        self.table.setSelectionBehavior(QtWidgets.QAbstractItemView.SelectionBehavior.SelectRows)
        self.table.setEditTriggers(QtWidgets.QAbstractItemView.EditTrigger.DoubleClicked)
        self.table.itemChanged.connect(self.on_item_editado)  # 👈 detectar edición
        self.table.setStyleSheet("""
            QTableWidget {
                background-color: #ffffff; 
                gridline-color: #B3E5FC; 
                font-size: 11pt;
                border-radius: 12px;
            }
            QHeaderView::section {
                background-color: qlineargradient(spread:pad, x1:0, y1:0, x2:1, y2:0, stop:0 #B3E5FC, stop:1 #81D4FA);
                font-weight: bold; border: 1px solid #B3E5FC;
            }
            QTableWidget::item:selected {background-color: #81D4FA;}
        """)
        layout.addWidget(self.table)

    def crear_boton_gradiente(self, texto, color_inicial, color_hover, funcion):
        btn = QtWidgets.QPushButton(texto)
        btn.setStyleSheet(f"""
            QPushButton {{
                color: white;
                border-radius: 15px;
                padding: 12px 20px;
                font-weight: bold;
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0, stop:0 {color_inicial}, stop:1 {color_hover});
            }}
            QPushButton:hover {{
                background: qlineargradient(x1:0, y1:0, x2:1, y2:0, stop:0 {color_hover}, stop:1 {color_inicial});
            }}
        """)
        shadow = QtWidgets.QGraphicsDropShadowEffect()
        shadow.setBlurRadius(15)
        shadow.setOffset(3, 3)
        shadow.setColor(QtGui.QColor(0,0,0,120))
        btn.setGraphicsEffect(shadow)
        btn.clicked.connect(funcion)
        return btn

    def on_enviar(self):
        nombre = self.entry_nombre.text().strip()
        horas_text = self.entry_horas.text().strip()
        try:
            horas = float(horas_text)
        except ValueError:
            QMessageBox.critical(self, "Error", "Horas debe ser un número")
            return
        if not nombre:
            QMessageBox.critical(self, "Error", "Debes ingresar un nombre de tarea")
            return
        self.enviar_tarea(nombre, horas)
        self.entry_nombre.clear()
        self.entry_horas.clear()

    def enviar_tarea(self, nombre, horas):
        id_tarea = str(uuid.uuid4())
        tarea_doc = {"id": id_tarea, "nombre": nombre, "hora": horas, "completada": False}
        db.collection("tareas").document(id_tarea).set(tarea_doc)
        mensaje = messaging.Message(
            data={"nombre": nombre, "horas": str(horas), "firestoreId": id_tarea},
            topic="tareas",
            android=messaging.AndroidConfig(priority="high")
        )
        try:
            response = messaging.send(mensaje)
            with open(LOG_FILE, "a", encoding="utf-8") as log:
                log.write(f"Tarea: {nombre}, Horas: {horas}, ID: {response}\n")
            QMessageBox.information(self, "✅ Éxito", f"Tarea enviada y guardada: {nombre}")
            self.actualizar_pantalla_tareas(animated=True)
        except Exception as e:
            QMessageBox.critical(self, "❌ Error", f"No se pudo enviar la tarea: {e}")

    def actualizar_pantalla_tareas(self, animated=False):
        self._suspend_item_changed = True
        self.table.setRowCount(0)
        self.doc_ids = {}

        total_activas = total_completadas = 0.0
        count_activas = count_completadas = 0

        for i, doc in enumerate(db.collection("tareas").stream()):
            data = doc.to_dict()
            estado = "Completada" if data.get("completada", False) else "Activa"
            row_pos = self.table.rowCount()
            self.table.insertRow(row_pos)
            self.doc_ids[row_pos] = doc.id  # 🔑 guardar referencia del documento por fila

            for col, val in enumerate([data.get("nombre",""), str(data.get("hora",0.0)), estado]):
                item = QTableWidgetItem(val)
                if col in [0,1]:
                    item.setFlags(item.flags() | QtCore.Qt.ItemFlag.ItemIsEditable)
                else:
                    item.setFlags(item.flags() & ~QtCore.Qt.ItemFlag.ItemIsEditable)
                self.table.setItem(row_pos, col, item)

            # Checkbox con animación fade-in
            checkbox = QCheckBox()
            checkbox.setChecked(data.get("completada", False))
            checkbox.stateChanged.connect(lambda state, doc_id=doc.id: self.actualizar_estado(doc_id, state))
            self.table.setCellWidget(row_pos, 3, checkbox)

            if animated:
                opacity_effect = QtWidgets.QGraphicsOpacityEffect()
                checkbox.setGraphicsEffect(opacity_effect)
                anim = QPropertyAnimation(opacity_effect, b"opacity")
                anim.setDuration(600)
                anim.setStartValue(0)
                anim.setEndValue(1)
                anim.setEasingCurve(QEasingCurve.Type.InOutCubic)
                QTimer.singleShot(i*150, anim.start)

            if estado=="Activa":
                total_activas += data.get("hora",0.0)
                count_activas += 1
            else:
                total_completadas += data.get("hora",0.0)
                count_completadas += 1

        self.label_resumen.setText(
            f"🟢 Activas: {count_activas} | Total horas activas: {total_activas}    "
            f"✅ Completadas: {count_completadas} | Total horas completadas: {total_completadas}"
        )
        self._suspend_item_changed = False

    def on_item_editado(self, item):
        if self._suspend_item_changed:
            return

        row = item.row()
        col = item.column()
        doc_id = self.doc_ids.get(row)

        if col == 0:  # nombre
            campo = "nombre"
            valor = item.text()
        elif col == 1:  # horas
            campo = "hora"
            try:
                valor = float(item.text())
            except ValueError:
                QMessageBox.warning(self, "⚠️ Error", "Horas debe ser un número válido")
                self.actualizar_pantalla_tareas(animated=False)
                return
        else:
            return

        db.collection("tareas").document(doc_id).update({campo: valor})

    def actualizar_estado(self, doc_id, estado):
        db.collection("tareas").document(doc_id).update({"completada": bool(estado)})
        self.actualizar_pantalla_tareas(animated=True)

    def mostrar_historial(self):
        try:
            with open(LOG_FILE, "r", encoding="utf-8") as log:
                contenido = log.read()
        except FileNotFoundError:
            contenido = "No hay tareas enviadas todavía."
        dlg = QtWidgets.QDialog(self)
        dlg.setWindowTitle("Historial de Tareas")
        dlg.setGeometry(150, 150, 500, 350)
        layout = QtWidgets.QVBoxLayout(dlg)
        text_area = QtWidgets.QTextEdit()
        text_area.setReadOnly(True)
        text_area.setText(contenido)
        layout.addWidget(text_area)
        dlg.show()

    def vaciar_firestore(self):
        confirm = QMessageBox.question(self, "Confirmar", "¿Seguro que quieres borrar todas las tareas de Firebase?",
                                       QMessageBox.StandardButton.Yes | QMessageBox.StandardButton.No)
        if confirm == QMessageBox.StandardButton.Yes:
            try:
                for doc in db.collection("tareas").stream():
                    doc.reference.delete()
                self.actualizar_pantalla_tareas(animated=True)
                QMessageBox.information(self, "✅ Éxito", "Todas las tareas han sido eliminadas.")
            except Exception as e:
                QMessageBox.critical(self, "❌ Error", f"No se pudo vaciar Firebase: {e}")

if __name__ == "__main__":
    app = QtWidgets.QApplication(sys.argv)
    ventana = TareasUltraPremiumApp()
    ventana.show()
    sys.exit(app.exec())
