"""
Cliente de línea de comandos para la biblioteca de música.
Demuestra que CUALQUIER programa que hable HTTP puede ser cliente del servicio.

Uso:
    python cliente.py listar
    python cliente.py subir mi_cancion.mp3 "Título" "Artista"
    python cliente.py descargar <id> salida.mp3
    python cliente.py eliminar <id>

Cambia el servidor con la variable de entorno SERVIDOR, por ejemplo:
    SERVIDOR=http://localhost:5001 python cliente.py listar
"""
import os
import sys

import requests

SERVIDOR = os.environ.get("SERVIDOR", "http://localhost:5000")


def listar():
    r = requests.get(f"{SERVIDOR}/api/canciones", timeout=10)
    for c in r.json():
        print(f"[{c['id']}] {c['titulo']} - {c['artista']}")


def subir(ruta, titulo="", artista=""):
    with open(ruta, "rb") as f:
        r = requests.post(
            f"{SERVIDOR}/api/canciones",
            files={"archivo": f},
            data={"titulo": titulo, "artista": artista},
            timeout=60,
        )
    print(r.status_code, r.json())


def descargar(id_cancion, salida):
    r = requests.get(f"{SERVIDOR}/api/canciones/{id_cancion}/audio", timeout=60)
    if r.status_code != 200:
        print(r.status_code, r.json())
        return
    with open(salida, "wb") as f:
        f.write(r.content)
    print(f"Guardado en {salida}")


def eliminar(id_cancion):
    r = requests.delete(f"{SERVIDOR}/api/canciones/{id_cancion}", timeout=10)
    print(r.status_code, r.json())


if __name__ == "__main__":
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(1)
    comando, args = sys.argv[1], sys.argv[2:]
    {"listar": listar, "subir": subir, "descargar": descargar, "eliminar": eliminar}[comando](*args)
