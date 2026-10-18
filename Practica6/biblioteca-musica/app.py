"""
Biblioteca de música - Servicio web con Flask
=============================================
Arquitectura: múltiples clientes <-> servidor(es) mediante HTTP (REST).

Endpoints:
    GET    /                      -> página web cliente (HTML)
    GET    /api/canciones         -> lista todas las canciones (JSON)
    GET    /api/canciones/<id>    -> metadatos de una canción (JSON)
    GET    /api/canciones/<id>/audio -> archivo de audio (streaming)
    POST   /api/canciones         -> sube una canción (multipart/form-data)
    DELETE /api/canciones/<id>    -> elimina una canción
"""
import json
import os
import threading
import uuid

from flask import Flask, jsonify, render_template, request, send_from_directory
from werkzeug.utils import secure_filename

BASE_DIR = os.path.abspath(os.path.dirname(__file__))
UPLOAD_DIR = os.path.join(BASE_DIR, "uploads")
DB_FILE = os.path.join(BASE_DIR, "canciones.json")
EXTENSIONES_PERMITIDAS = {"mp3", "wav", "ogg", "m4a", "flac"}

app = Flask(__name__)
app.config["MAX_CONTENT_LENGTH"] = 50 * 1024 * 1024  # límite 50 MB por archivo
os.makedirs(UPLOAD_DIR, exist_ok=True)

# Varios clientes pueden pedir cosas a la vez: usamos un candado para que
# dos peticiones no escriban el archivo JSON al mismo tiempo.
_lock = threading.Lock()


# ---------------------------------------------------------------- "Base de datos"
def cargar_db():
    if not os.path.exists(DB_FILE):
        return []
    with open(DB_FILE, "r", encoding="utf-8") as f:
        return json.load(f)


def guardar_db(canciones):
    with open(DB_FILE, "w", encoding="utf-8") as f:
        json.dump(canciones, f, ensure_ascii=False, indent=2)


def extension_valida(nombre):
    return "." in nombre and nombre.rsplit(".", 1)[1].lower() in EXTENSIONES_PERMITIDAS


def buscar(id_cancion):
    return next((c for c in cargar_db() if c["id"] == id_cancion), None)


# ---------------------------------------------------------------- Rutas
@app.route("/")
def index():
    return render_template("index.html")


@app.route("/api/canciones", methods=["GET"])
def listar():
    return jsonify(cargar_db()), 200


@app.route("/api/canciones/<id_cancion>", methods=["GET"])
def detalle(id_cancion):
    cancion = buscar(id_cancion)
    if cancion is None:
        return jsonify({"error": "Canción no encontrada"}), 404
    return jsonify(cancion), 200


@app.route("/api/canciones/<id_cancion>/audio", methods=["GET"])
def audio(id_cancion):
    cancion = buscar(id_cancion)
    if cancion is None:
        return jsonify({"error": "Canción no encontrada"}), 404
    # conditional=True habilita peticiones "Range", necesarias para que el
    # reproductor del navegador pueda adelantar/retroceder la canción.
    return send_from_directory(UPLOAD_DIR, cancion["archivo"], conditional=True)


@app.route("/api/canciones", methods=["POST"])
def subir():
    if "archivo" not in request.files:
        return jsonify({"error": "Falta el campo 'archivo'"}), 400
    archivo = request.files["archivo"]
    if archivo.filename == "" or not extension_valida(archivo.filename):
        return jsonify({"error": f"Formato no permitido. Usa: {sorted(EXTENSIONES_PERMITIDAS)}"}), 400

    id_cancion = uuid.uuid4().hex[:8]
    nombre_original = secure_filename(archivo.filename)
    nombre_guardado = f"{id_cancion}_{nombre_original}"
    archivo.save(os.path.join(UPLOAD_DIR, nombre_guardado))

    cancion = {
        "id": id_cancion,
        "titulo": request.form.get("titulo") or os.path.splitext(nombre_original)[0],
        "artista": request.form.get("artista") or "Desconocido",
        "archivo": nombre_guardado,
    }
    with _lock:
        canciones = cargar_db()
        canciones.append(cancion)
        guardar_db(canciones)
    return jsonify(cancion), 201


@app.route("/api/canciones/<id_cancion>", methods=["DELETE"])
def eliminar(id_cancion):
    with _lock:
        canciones = cargar_db()
        cancion = next((c for c in canciones if c["id"] == id_cancion), None)
        if cancion is None:
            return jsonify({"error": "Canción no encontrada"}), 404
        canciones.remove(cancion)
        guardar_db(canciones)
    ruta = os.path.join(UPLOAD_DIR, cancion["archivo"])
    if os.path.exists(ruta):
        os.remove(ruta)
    return jsonify({"mensaje": "Canción eliminada"}), 200


@app.errorhandler(413)
def demasiado_grande(_):
    return jsonify({"error": "El archivo supera los 50 MB"}), 413


if __name__ == "__main__":
    # El puerto se puede cambiar: así levantas VARIOS servidores (ver README).
    puerto = int(os.environ.get("PORT", 5000))
    app.run(host="0.0.0.0", port=puerto, debug=True)
