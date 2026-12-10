La asistencia de IA se utilizó únicamente para redactar este README.

# Sistema de Gestión de Biblioteca Digital

Proyecto académico independiente. Tres aplicaciones Maven / Spring Boot 4.2.0 / Java 21, Spring Data Redis, NGINX y Docker Compose.

## Arranque en Windows

1. Extraer el ZIP en una carpeta nueva; no copiar encima de otros proyectos.
2. Abrir Docker Desktop y esperar que el motor esté listo.
3. Abrir la carpeta `biblioteca-microservicios` en VS Code y abrir una terminal PowerShell.
4. Ejecutar `docker compose config`, luego `docker compose up -d --build` y `docker compose ps`. NGINX carga su configuración desde `nginx/nginx.conf`.
5. Cuando arranquen las aplicaciones, probar `/catalogo/health`, `/prestamos/health` y `/miembros/health` a través del gateway. Si hay 502 durante el arranque, revisar `docker compose logs` y repetir después de que Spring Boot termine de iniciar.
6. Para ejecutar todos los endpoints y verificar la caché, usar `powershell -ExecutionPolicy Bypass -File .\pruebas.ps1` (solo para ese proceso; no cambia la política permanente del equipo).

Si algún puerto está ocupado, no detener ni eliminar otros proyectos sin revisarlos. `docker compose down` desde esta carpeta detiene solo este proyecto. No utilizar `docker system prune`.

## Arquitectura

Gateway localhost:8081 -> catálogo 8091, préstamos 8092, miembros 8093. Redis usa 6379 dentro de Docker y se publica en localhost:6380; cada aplicación usa su propio namespace de claves. Las aplicaciones no se llaman entre ellas.

| Método | URL a través del gateway | TTL |
|---|---|---|
| GET | http://localhost:8081/libros/978-3-16-148410-0 | 60 s |
| POST | http://localhost:8081/libros | — |
| GET | http://localhost:8081/catalogo/health | — |
| POST | http://localhost:8081/prestamos | — |
| GET | http://localhost:8081/prestamos/PRE-001 | 60 s |
| PUT | http://localhost:8081/prestamos/PRE-001/devolver | — |
| GET | http://localhost:8081/prestamos/health | — |
| GET | http://localhost:8081/miembros/M001 | 120 s |
| POST | http://localhost:8081/miembros | — |
| GET | http://localhost:8081/miembros/health | — |

## Ejemplos de pruebas manuales

En Postman o navegador (GET), abrir dos veces consecutivas:

- http://localhost:8081/libros/978-3-16-148410-0
- http://localhost:8081/prestamos/PRE-001
- http://localhost:8081/miembros/M001

La primera consulta de una clave nueva devuelve `fuente: BASE DE DATOS`; la segunda `fuente: CACHE Redis` si se ejecuta antes del TTL. El campo `tiempoMs` muestra el tiempo medido, no un tiempo fijo. Si ya consultaste un ejemplo, espera su TTL o crea otro registro. El PUT de devolución invalida la clave para evitar devolver un estado anterior.

POST /libros (JSON):
```json
{"isbn":"978-1-234-56789-0","titulo":"Libro nuevo","autor":"Autor","genero":"Novela","anioPublicacion":2026,"disponible":true,"copiasTotales":5,"copiasDisponibles":3}
```
POST /miembros (JSON):
```json
{"nombre":"Ana Pérez","email":"ana@example.com","tipoMiembro":"DOCENTE"}
```
POST /prestamos (JSON, usar los IDs deseados):
```json
{"isbn":"978-1-234-56789-0","miembroId":"M002"}
```
La devolución usa el ID devuelto por POST, sin body.

## Decisiones de implementación

- Base de datos simulada en memoria (ConcurrentHashMap) por microservicio, con retardo de 80 ms en el camino sin caché. No existe una base SQL; los registros nuevos se pierden al reiniciar. Redis sí es real y los tiempos de respuesta se miden, no se fabrican.
- Se asume plazo de préstamo de 14 días por el ejemplo del PDF; las fechas son cadenas ISO yyyy-MM-dd. Los estados son ACTIVO, ATRASADO y DEVUELTO.
- La independencia impide actualizar automáticamente las copias de catálogo o los préstamos activos de miembros desde el servicio de préstamos; se respetan los modelos sin comunicación entre servicios.
- Los puertos publicados se limitan a localhost. Redis usa claves con prefijos por servicio y ejecución, evitando datos obsoletos al reiniciar la BD simulada.
- Las capturas deben salir de una ejecución real. Este código no ha sido compilado ni ejecutado con Docker en el entorno de preparación.

## Evidencias para entregar

1. Repositorio GitHub/GitLab con los archivos de esta carpeta (sin `target/`).
2. Captura de `docker compose ps` con los cinco contenedores.
3. Capturas de BASE DE DATOS y CACHE Redis de cada uno de los tres servicios.
4. Capturas de las pruebas por el Gateway en puerto 8081.

Para detener y eliminar los contenedores y la red de este proyecto, ejecutar `docker compose down` desde esta carpeta.

Para inspeccionar claves y TTL: `docker compose exec redis redis-cli --scan --pattern 'biblioteca:*'`, luego `docker compose exec redis redis-cli TTL "clave-completa"`.
