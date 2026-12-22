# Registro de personas

El servidor HTTP escucha en `8084` por defecto. Se puede cambiar con
`SERVER_PORT`; este puerto es independiente de `DB_PORT` para MySQL.

`POST /personas` es publico y recibe JSON con `nombre` y `correo`. Ambos son
obligatorios, tienen un maximo de 100 puntos de codigo Unicode y se guardan sin espacios
exteriores. El correo se valida por formato y es unico distinguiendo
mayusculas de minusculas; no se consulta un proveedor externo.

El formato admite caracteres ASCII: la parte local (maximo 64 caracteres)
permite letras, numeros y los simbolos ``!#$%&'*+/=?^_`{|}~-``, con puntos
separando segmentos no vacios. El dominio tiene etiquetas de hasta 63
caracteres formadas por letras, numeros y guiones interiores, separadas por
puntos. No admite direcciones entre comillas, dominios literales ni Unicode.
Esta regla no comprueba que la direccion exista.

La respuesta 201 incluye `id`, `nombre` y `correo`. Las solicitudes invalidas
devuelven 400, los correos duplicados 409 y los errores internos 500. La
documentacion esta disponible en `/v3/api-docs` y `/swagger-ui.html`.

`GET /personas/{id}` es publico y devuelve `id`, `nombre` y `correo` con
estado 200. El ID debe ser un entero positivo de 64 bits; un ID invalido
devuelve 400, una persona inexistente 404 y un error interno 500. Cualquier
consumidor que conozca el ID puede consultar el correo: no hay autenticacion
ni control de acceso en esta operacion.

`GET /personas` exige una unica cabecera `X-Role: ADMIN` y expone ID, nombre y correo
de todas las personas. Sin ella o con otro valor responde 403. Es una simulacion:
la cabecera no autentica al usuario. Admite `page` (entero de 32 bits desde 0, por defecto 0)
y `size` (de 1 a 100, por defecto 20); devuelve 400 para parametros invalidos.
Los resultados se ordenan por ID ascendente, sin filtros, y la respuesta incluye
`personas`, `page`, `size` y `hasNext`. Una pagina sin resultados devuelve
`personas: []` y `hasNext: false`. Las paginas reflejan los datos al momento
de cada consulta, sin garantizar una instantanea entre solicitudes.

El endpoint usa rutas funcionales WebFlux, un handler y mappers MapStruct con
configuracion compartida. `PersonaOpenApiConfig` declara el contrato y el
manejador global traduce y escribe los errores HTTP.
El modelo valida sus invariantes al construirse y `Correo` encapsula la
normalizacion y validacion de la direccion.

El filtro `RoleAuthorizationWebFilter` acepta reglas `RouteRoleRule` como beans
Spring, con metodo, patron de ruta, roles permitidos y mensaje de rechazo.
El listado exige `ADMIN`; el registro, la consulta por ID y Swagger no tienen
reglas de roles. Se exige una unica cabecera `X-Role` que coincida con
todas las reglas aplicables. Esta cabecera no autentica al usuario; para
confiar en ella se necesita un gateway autenticado que la sobrescriba y
restrinja el acceso directo al servicio.

La aplicacion usa MySQL 8.4 y R2DBC. Copia `.env.example` a `.env`,
configura las credenciales locales y arranca `docker compose up -d`.
Compose carga `.env`, pero la aplicacion requiere exportar `DB_HOST`,
`DB_PORT`, `DB_NAME`, `DB_USERNAME` y `DB_PASSWORD` en su entorno.

La instancia es independiente: `localhost:3310`, base `persona_db`, usuario
`persona_user` y volumen propio. Dentro del contenedor MySQL usa 3306.
Los puertos locales de los otros micros son tecnologia 3307, capacidad 3308
y bootcamp 3309. No uses el mismo nombre de proyecto Compose para los micros.
Compose publica los puertos en todas las interfaces del equipo; restringe el
acceso mediante el firewall si no deseas conexiones desde otros equipos.
Actualiza tambien `DB_PORT` en el entorno de la aplicacion y en las
configuraciones de ejecucion del IDE; despues ejecuta `docker compose up -d`.

En IntelliJ crea una conexion MySQL con esos datos e ingresa `DB_PASSWORD`
desde tu `.env`. Para ver todos los esquemas de esta instancia, crea otra
conexion como `root` usando `MYSQL_ROOT_PASSWORD`, sin limitar la base, y
selecciona los esquemas en Schemas. Root ya lo crea la imagen al inicializar
el volumen; no lo uses en la aplicacion. No existe un root global entre
contenedores: cada servidor requiere su propia conexion.

Las variables de inicializacion solo se aplican a volumenes nuevos. Cambiar
`.env` no cambia claves ni migra datos existentes de una instancia compartida.
Respalda y migra esos datos explicitamente si los hay; no elimines volumenes
para corregir credenciales. Guarda las claves en el IDE, no en Git.

El unico archivo `application.yaml` activa `schema.sql` para los perfiles
`local` y `dev`; sin perfil, en `staging` y en `prod` la inicializacion esta
desactivada. El esquema debe prepararse antes del despliegue. Una tabla
`personas` ya existente no se modifica con `CREATE TABLE IF NOT EXISTS`.
El cambio de motor no migra ni elimina datos existentes de PostgreSQL.

Para eliminar la tabla
anterior del arquetipo y todos sus registros, revisar el entorno, hacer un
respaldo y ejecutar manualmente `migrations\001-eliminar-users.sql`. La
migracion no se ejecuta automaticamente.

La clave del antiguo servicio externo se encontraba en la configuracion
versionada. Eliminarla del archivo actual no la elimina del historial:
revocarla o rotarla si sigue vigente.

## Inscripcion en bootcamps (HU 7)

`POST /personas/{personaId}/inscripciones` es publico (sin autenticacion) y recibe
`{ "bootcampIds": [1, 2] }`: entre 1 y 5 identificadores positivos y no repetidos.
La operacion es todo o nada y responde `201` con `personaId` y las inscripciones
creadas (`bootcampId`, `nombre`, `fechaLanzamiento`, `duracionDias`, `fechaFin`,
`horaInicio`, `horaFin`).

Reglas:
- Cada bootcamp ocurre todos los dias entre `fechaLanzamiento` y `fechaFin`
  (`fechaLanzamiento + duracionDias - 1`), de `horaInicio` a `horaFin`, siempre en
  la zona America/Bogota (formato `HH:mm`). Se pueden inscribir dos bootcamps el mismo
  dia en horarios distintos; que uno termine justo cuando empieza otro es valido.
- Hay solapamiento si los rangos de fechas se cruzan y los horarios diarios se cruzan por
  mas de un instante.
- Maximo 5 bootcamps activos (en curso o futuros) por persona; los finalizados no cuentan
  pero no se puede inscribir en uno finalizado. El limite se garantiza bloqueando la fila
  de la persona dentro de una transaccion (`SELECT ... FOR UPDATE`) y la unicidad
  `(persona_id, bootcamp_id)` esta respaldada por una restriccion de la base de datos.
- Las fechas y horas del bootcamp se copian a la tabla `inscripciones` al inscribir.

| Caso | Estado |
| --- | --- |
| `personaId` o cuerpo invalidos | 400 |
| Persona o bootcamp inexistente | 404 |
| Inscripcion repetida, solapamiento, mas de 5 activos o bootcamp finalizado | 409 |
| ms-bootcamp no disponible, con timeout o respuesta incoherente | 503 (no se guarda nada) |

Los bootcamps se consultan con `GET /bootcamps/{id}` de ms-bootcamp (HU 4A). Se configura
con `BOOTCAMP_SERVICE_BASE_URL` (por defecto
`http://localhost:8083`) y `BOOTCAMP_SERVICE_TIMEOUT` (por defecto `2s`); ante fallos
transitorios (5xx, conexion o timeout) se reintenta una vez. No hay circuit breaker.
Notificacion a ms-reporte (HU 8): cada inscripcion deja un aviso en la tabla `reportes_pendientes`
dentro de su misma transaccion (outbox). Una tarea en segundo plano envia cada 2s un
`POST /reportes/bootcamps/{bootcampId}/inscripciones` con `{personaId, nombre, correo}`
(ms-reporte es idempotente por `personaId`), sin afectar la respuesta. Cada envio tiene timeout
(`REPORT_SERVICE_TIMEOUT`, `2s`) y dos reintentos ante 5xx, conexion o timeout; cualquier fallo,
incluido un 404 (reporte aun inexistente), deja el aviso pendiente y se reintenta con esperas
crecientes de hasta 15s, incluso tras reiniciar. `REPORT_SERVICE_BASE_URL` por defecto
`http://localhost:8085`. La propiedad `report-service.delivery.enabled=false` desactiva el envio.
La tabla se crea con el perfil `local` o `dev`.

La tabla `inscripciones` se crea con `schema.sql` (perfiles `local` y `dev`); en otros
entornos debe crearse antes del despliegue. La prueba `InscripcionMySqlTest` usa las mismas
variables `HU10_*` y verifica el limite de cinco con solicitudes simultaneas.

La prueba opcional `PersonaMySqlTest` requiere una base MySQL 8.4 aislada
y desechable indicada con `HU10_R2DBC_URL`, `HU10_DB_USER` y
`HU10_DB_PASSWORD`. Inserta registros de prueba y verifica concurrencia real.
Las pruebas generan el reporte JaCoCo en `build\reports\jacoco\test`.
