# 🎵 Biblioteca de Música — Servicio web con Flask

## 1. Cómo ejecutarlo

```bash
python -m venv venv
source venv/bin/activate        # En Windows: venv\Scripts\activate
pip install -r requirements.txt
python app.py
```
Checar los Sockets Security Layer

Abre http://localhost:5000 en el navegador.

## 2. Arquitectura: múltiples clientes ↔ múltiples servidores

```
 Cliente 1 (navegador)  ──┐                      ┌──► Servidor A (puerto 5000) ──► uploads/ + canciones.json
 Cliente 2 (navegador)  ──┼──── HTTP (REST) ─────┤
 Cliente 3 (cliente.py) ──┘                      └──► Servidor B (puerto 5001) ──► uploads/ + canciones.json
```

- **Cliente**: cualquier programa que envíe peticiones HTTP (navegador con `index.html`, el script `cliente.py`, `curl`, una app móvil...).
- **Servidor**: `app.py`. Recibe peticiones, ejecuta la lógica y responde con JSON o con el audio.
- **Protocolo**: HTTP. Cada petición es independiente (*stateless*): el servidor no recuerda quién eres entre peticiones.
- **Estilo REST**: cada canción es un *recurso* con una URL, y el verbo HTTP indica la acción.

| Verbo  | URL                           | Acción                | Código de respuesta |
|--------|-------------------------------|-----------------------|---------------------|
| GET    | `/api/canciones`              | Listar canciones      | 200                 |
| GET    | `/api/canciones/<id>`         | Datos de una canción  | 200 / 404           |
| GET    | `/api/canciones/<id>/audio`   | Reproducir (stream)   | 200 / 206 / 404     |
| POST   | `/api/canciones`              | Subir canción         | 201 / 400 / 413     |
| DELETE | `/api/canciones/<id>`         | Eliminar canción      | 200 / 404           |

### Flujo de "reproducir una canción"
1. El navegador pide `GET /` → el servidor devuelve `index.html`.
2. El JavaScript pide `GET /api/canciones` → recibe un JSON con la lista.
3. El usuario pulsa ▶ → la etiqueta `<audio>` hace `GET /api/canciones/<id>/audio`.
4. El servidor responde con el archivo; el navegador lo reproduce mientras lo descarga (usa peticiones `Range`, por eso `conditional=True`).

### Flujo de "subir una canción"
1. El formulario envía `POST /api/canciones` con `multipart/form-data` (archivo + título + artista).
2. El servidor valida la extensión, guarda el archivo en `uploads/` con un nombre único y registra los metadatos en `canciones.json`.
3. Responde `201 Created` con el JSON de la canción nueva.

### Varios servidores
Puedes levantar más de un servidor ejecutando la misma app en puertos distintos:

```bash
PORT=5000 python app.py      # Servidor A
PORT=5001 python app.py      # Servidor B (otra terminal)
```

Cada servidor tiene su propia biblioteca. Un cliente elige a cuál hablarle cambiando la URL base
(`API` en `index.html`, o `SERVIDOR=http://localhost:5001 python cliente.py listar`).
En producción, un **balanceador de carga** (Nginx, etc.) repartiría las peticiones entre servidores
que compartan el mismo almacenamiento (base de datos + almacenamiento de archivos).

## 3. Sobre GitHub

**GitHub guarda tu código, pero NO ejecuta Flask.** GitHub Pages solo sirve archivos estáticos (HTML/CSS/JS),
no puede correr Python. Para que el servicio esté "vivo" en internet:

1. Sube este proyecto a un repositorio de GitHub (`git init`, `git add .`, `git commit`, `git push`).
2. Conecta ese repositorio a una plataforma que ejecute Python, por ejemplo **Render**, **Railway**,
   **PythonAnywhere** o **Fly.io**. Detectan `requirements.txt` y el `Procfile` (`gunicorn app:app`).
3. Cada `git push` re-despliega automáticamente tu servicio.

⚠️ Muchas plataformas gratuitas tienen disco **efímero**: los archivos subidos pueden borrarse al reiniciar.
Para algo permanente se usa un volumen persistente o almacenamiento externo (S3, Cloudinary...) y una base de datos real.

## 4. Probar con curl

```bash
curl http://localhost:5000/api/canciones
curl -F "archivo=@cancion.mp3" -F "titulo=Mi canción" -F "artista=Yo" http://localhost:5000/api/canciones
curl -X DELETE http://localhost:5000/api/canciones/<id>
```

## 5. Mejoras posibles
- Base de datos (SQLite / SQLAlchemy) en lugar de `canciones.json`.
- Usuarios y autenticación (quién sube qué).
- Búsqueda por título/artista, listas de reproducción.
- Validación del contenido real del audio (no solo la extensión).
