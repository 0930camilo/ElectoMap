# Backend de gestión de campaña electoral

API REST construida con Java 17, Spring Boot 3.x, Maven, Spring Security, JWT, Spring Data JPA y MySQL. Conserva las rutas y reglas de acceso existentes. La organización principal está bajo `com.campania` (`config`, `controller`, `dto`, `entity`, `exception`, `mapper`, `repository`, `security`, `service`, `specification` y `util`).

Hibernate mantiene el esquema con `spring.jpa.hibernate.ddl-auto=update`; Flyway, Liquibase y scripts SQL de migración no se usan. Para una base ya existente, respalda los datos antes de iniciar: Hibernate actualiza columnas y tablas de forma no destructiva, pero no sustituye cambios de datos de migraciones previas. El bootstrap de administrador opcional crea un usuario inicial mediante JPA, sin insertar credenciales por defecto.

## Requisitos

- JDK 17 o posterior.
- Maven (incluido mediante Maven Wrapper).
- MySQL 8, o Docker con Docker Compose.

## Ejecución con Docker Compose

1. Copia `.env.example` a `.env` y reemplaza `JWT_SECRET` y `BOOTSTRAP_ADMIN_PASSWORD` por valores propios seguros. El administrador inicial se crea solo si `BOOTSTRAP_ADMIN_ENABLED=true`.
2. Ejecuta `docker compose up --build`.
3. La API queda disponible en `http://localhost:8080`; MySQL usa la base `sigiv`, usuario `appuser`, contraseña `DB_PASSWORD` y volumen persistente. El estado de la base puede consultarse en `http://localhost:8080/actuator/health`. Las métricas se consultan en `/actuator/metrics` y requieren autenticación con una cuenta ADMIN; por ejemplo, `/actuator/metrics/http.server.requests`. Son acumulados del proceso activo, no un historial persistente ni una medición directa de CPU/costo de Vercel.

## Ejecución local

Configura las variables requeridas antes de iniciar (PowerShell):

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/sigiv?serverTimezone=UTC"
$env:DB_USER = "appuser"
$env:DB_PASSWORD = "<contraseña-local>"
$env:JWT_SECRET = "<secreto-aleatorio-de-al-menos-32-bytes>"
$env:BOOTSTRAP_ADMIN_ENABLED = "true"
$env:BOOTSTRAP_ADMIN_USERNAME = "admin"
$env:BOOTSTRAP_ADMIN_PASSWORD = "<contraseña-segura>"
.\mvnw.cmd spring-boot:run
```

Hibernate crea y actualiza las tablas al iniciar. La cuenta inicial es opcional; si ya existe el nombre configurado, no se modifica. También se pueden configurar `PORT` (8080 por defecto), `JWT_EXPIRATION_MS`, `CORS_ALLOWED_ORIGINS`, `LOGIN_MAX_ATTEMPTS` (5 por defecto), `OCR_TESSDATA_PATH` y `OCR_LANGUAGES`. El backend permite siempre los orígenes locales estándar de Capacitor (`https://localhost`, `http://localhost` y `capacitor://localhost`); `CORS_ALLOWED_ORIGINS` agrega los orígenes web que necesite la aplicación.

El login bloquea temporalmente el nombre de usuario después de 5 intentos fallidos dentro de 15 minutos. Cada fallo devuelve los intentos restantes en `data.remainingAttempts` y en la cabecera `X-Login-Attempts-Remaining`; el bloqueo devuelve `0`, `429 Too Many Requests` y el tiempo restante en `data.retryAfterMinutes`, `data.retryAfterSeconds` (segundos adicionales) y `data.retryAfterTotalSeconds`, además de la cabecera `Retry-After`. Un inicio de sesión correcto elimina el contador. Los contadores se guardan en la base de datos con una clave hash, y los fallos se registran sin guardar la contraseña.

### Git Bash / MINGW64

Define las variables requeridas en la misma terminal antes de ejecutar Maven. Ajusta URL, usuario y contraseña para que coincidan con tu instancia local de MySQL; genera un secreto JWT aleatorio y no lo publiques:

```bash
export DB_URL='jdbc:mysql://localhost:3306/sigiv?serverTimezone=UTC'
export DB_USER='appuser'
export DB_PASSWORD='apppass'
export JWT_SECRET="$(openssl rand -base64 48)"
mvn clean spring-boot:run -U
```

Estas variables solo duran mientras siga abierta esa terminal. Si MySQL no está iniciado, levántalo primero o usa `docker compose up --build` después de configurar `.env`.

## Pruebas y empaquetado

Las pruebas usan H2 en memoria y no requieren MySQL:

```powershell
.\mvnw.cmd test
.\mvnw.cmd package
```

## API

- Documentación interactiva: `http://localhost:8080/swagger-ui.html`
- OpenAPI: `http://localhost:8080/api-docs`
- Las respuestas usan `{ "success": true, "message": "...", "data": ... }`. Las listas paginadas incluyen contenido y metadatos de página.
- Iniciar sesión con `POST /api/auth/login`; enviar el token como `Authorization: Bearer <token>`.
- Solicitar recuperación con `POST /api/auth/solicitar-recuperacion` y `{"email":"persona@example.com"}`. La respuesta es genérica para no revelar si la cuenta existe.
- Cambiar la contraseña con `POST /api/auth/restablecer-contrasena` y `{"token":"...","nuevaClave":"..."}`. La clave debe tener entre 12 y 72 caracteres; el enlace expira en 20 minutos y solo se puede usar una vez.

La recuperación de contraseña usa el SMTP global del servidor, configurado con `MAIL_DEFAULT_HOST` (por defecto `smtp.gmail.com`), `MAIL_DEFAULT_PORT` (por defecto `587`), `MAIL_DEFAULT_STARTTLS` (por defecto `true`), `MAIL_USERNAME`, `MAIL_PASSWORD` y opcionalmente `MAIL_FROM` (por defecto toma `MAIL_USERNAME`). Configure estas variables en el entorno del backend. Los correos de recuperación usan este remitente global; no leen ni modifican la configuración SMTP de eventos. Las invitaciones a eventos usan Gmail SMTP por administrador: `GET /api/correo/configuracion` consulta el estado y `PUT /api/correo/configuracion` recibe únicamente `{"claveAplicacion":"..."}`. El correo de origen y el usuario SMTP se toman del correo guardado en `Usuario.email`; se usan `smtp.gmail.com`, puerto `587` y STARTTLS. Registra el correo del aspirante en su perfil antes de guardar la clave de aplicación. La clave SMTP se guarda como texto normal en la base de datos porque así se solicitó para el entorno local; esto permite que cualquier persona con acceso de lectura a la BD o a sus respaldos la vea. No uses este modo en producción. La respuesta nunca devuelve la clave SMTP.

Una vez configurado el correo, el administrador puede actualizar sus eventos con `PUT /api/eventos/{id}` (recibe el mismo cuerpo de `POST /api/eventos`), eliminarlos con `DELETE /api/eventos/{id}` y cambiar la clave SMTP con `PUT /api/correo/configuracion/clave-aplicacion` y `{"claveAplicacion":"nueva clave"}`. Las operaciones de eventos se limitan a los eventos propios del administrador autenticado. También puede enviar un evento a uno o varios líderes activos de su organización por correo con `POST /api/eventos/{id}/enviar`, por SMS a los líderes con `POST /api/eventos/{id}/enviar-sms`, o por SMS a los posibles votantes asociados a los líderes seleccionados con `POST /api/eventos/{id}/enviar-sms-votantes`; los tres reciben `{"liderIds":[1,2]}`. El envío a votantes solo incluye registros vigentes con `aceptaSms=true`, e informa cuántos no tenían consentimiento, cuántos no tenían teléfono válido y qué envíos fallaron. En SMS, `enviados` significa que el gateway respondió `status: success`; no es una confirmación de entrega del operador al teléfono. El envío por correo requiere email y el envío por SMS usa el teléfono registrado del destinatario. Los SMS se envían mediante el gateway configurado en la sección siguiente.

El envío de SMS usa el microservicio `https://sms-gateway-be.vercel.app/sendSMS`. Para activarlo, configure `SMS_ENABLED=true`, `SMS_GATEWAY_USERNAME` y `SMS_GATEWAY_PASSWORD` en el entorno del backend; `SMS_GATEWAY_URL` permite cambiar el endpoint y por defecto usa la URL anterior. Las credenciales se envían mediante autenticación HTTP Basic y el cuerpo multipart incluye `PHONE` y `MESSAGE`; no las envíe desde la app ni las guarde en el repositorio. Por seguridad, `SMS_ENABLED` permanece en `false` por defecto. Al registrar un posible votante con teléfono, si se omite `aceptaSms` se asume `true`; enviar `aceptaSms: false` evita el SMS. La app debería enviar este campo explícitamente de acuerdo con la autorización de la persona. Los teléfonos móviles colombianos de 10 dígitos se guardan y envían con prefijo `+57`; los que ya vienen con código de país se conservan normalizados. El SMS de bienvenida se envía después de confirmar el registro en la base de datos; si el gateway falla, el registro no se revierte y el fallo se registra en el backend. Las importaciones masivas mantienen SMS desactivado por defecto. Los SMS de evento comienzan con el nombre completo del destinatario (líder o votante), omiten el título y tipo para reducir el texto, e incluyen invitación, fecha, lugar y descripción; terminan con “Att.” seguido del nombre completo del administrador remitente. El correo de invitación se dirige al líder en el saludo inicial y termina con “Att.” seguido del nombre completo del administrador, sin firma de marca. Si el texto supera un segmento, la aplicación Android del gateway debe dividirlo con `divideMessage()` y `sendMultipartTextMessage()` para que las partes se entreguen como un único mensaje cuando el dispositivo receptor lo soporte; cada segmento puede cobrarse por separado. El endpoint de envío SMS de eventos usa el teléfono del destinatario, normaliza números móviles colombianos de 10 dígitos a `+57` y devuelve los IDs de destinatarios cuyo envío falló. `POST /api/sms/prueba` envía un texto de prueba y `POST /api/sms/enviar` también requiere `consentimientoConfirmado: true`; ambos requieren una cuenta ADMIN autenticada. Si el gateway está desactivado, las pruebas responden `503 Service Unavailable`; errores de conexión o rechazo del gateway se informan como `502 Bad Gateway`.

| Recurso | Rutas principales | Acceso |
| --- | --- | --- |
| Sesión | `POST /api/auth/login`, `POST /api/auth/solicitar-recuperacion`, `POST /api/auth/restablecer-contrasena` | Público |
| Cabeceras | `GET/POST /api/cabeceras`, `GET/PUT /api/cabeceras/{id}`, `PATCH /api/cabeceras/{id}/estado`, `GET /api/lideres/me/cabecera` | Gestión `ADMIN`; el líder autenticado solo consulta la ubicación de su propia cabecera |
| Eventos | `GET/POST /api/eventos`, `GET/PUT/DELETE /api/eventos/{id}`, `POST /api/eventos/{id}/enviar`, `POST /api/eventos/{id}/enviar-sms`, `POST /api/eventos/{id}/enviar-sms-votantes` | Solo `ADMIN`; cada administrador consulta y modifica sus propios eventos y puede enviarlos a líderes por correo/SMS o a los votantes consentidos de líderes seleccionados por SMS |
| Correo de eventos | `GET/PUT /api/correo/configuracion`, `PUT /api/correo/configuracion/clave-aplicacion` | Solo `ADMIN`; configuración SMTP privada de cada administrador |
| Líderes | `GET/POST /api/lideres`, `GET/PUT /api/lideres/{id}`, `PATCH /api/lideres/{id}/estado`, `GET /api/lideres/me` | Gestión `ADMIN`; perfil propio `LIDER`; el administrador puede restablecer la clave del líder al actualizarlo |
| Posibles votantes | `GET/POST /api/votantes`, `GET /api/votantes/exportar`, `POST /api/votantes/administrador`, `GET /api/votantes/{id}`, `GET /api/votantes/documento/{documento}`, `PUT /api/votantes/{id}`, `PATCH /api/votantes/{id}/estado`, `DELETE /api/votantes/{id}` | Consulta autenticada; exportación Excel `ADMIN` (una hoja por cabecera propia); registro `LIDER` o `ADMIN` (para `ADMIN`, asigna por documento del líder); eliminación lógica `ADMIN` o el `LIDER` responsable del votante |
| OCR de captura | `POST /api/votantes/ocr/censo` | `ADMIN` o `LIDER`; recibe imagen `PNG`/`JPEG` como multipart `imagen` y devuelve campos detectados para revisión |
| Asignaciones e importación | `PUT /api/votantes/{id}/lider`, `GET /api/votantes/{id}/historial-asignaciones`, `DELETE /api/votantes/{id}`, `GET /api/votantes/importaciones/plantilla`, `POST /api/votantes/importaciones/validar`, `POST /api/votantes/importaciones`, `POST /api/votantes/importaciones/reporte-errores` | Gestión de asignaciones `ADMIN`; descarga de plantilla e importación `ADMIN` o `LIDER` (el líder solo importa para sí mismo); el historial solo devuelve líder anterior, líder nuevo, motivo y fecha |
| Perfil | `PUT /api/perfil/me` | `ADMIN` y `LIDER`; edita sus propios datos, usuario y clave |
| Usuarios | `GET /api/usuarios`, `POST /api/usuarios/administradores`, `PATCH /api/usuarios/{id}/estado` | Solo `ADMIN`; las cuentas de líder se administran desde `/api/lideres` |
| Paneles | `GET /api/dashboard/admin`, `GET /api/dashboard/lider` | `ADMIN` o `LIDER`, respectivamente |
| Asistente | `POST /api/chat` | `ADMIN` y `LIDER`; consulta solo datos del usuario/organización autenticados |
| Análisis e informes | `/api/ai/reports`, `/api/ai/charts/municipio/{nombre}`, `POST /api/ai/charts/comparar` | `ADMIN` y `LIDER`; los informes y datos se aíslan por cuenta y organización |
| Auditoría | `GET /api/auditoria` | Solo `ADMIN` |

Los listados aceptan paginación Spring (`page`, `size`, `sort`); el tamaño máximo es 100. `GET /api/cabeceras` acepta el parámetro opcional `nombre` para buscar coincidencias parciales, sin distinguir mayúsculas y minúsculas (por ejemplo, `?nombre=centro` puede devolver “Centro Norte” y “Centro Sur”). `GET /api/votantes` también acepta filtros por documento de votante, nombres, apellidos, teléfono, estado, cabecera y documento del líder (`liderDocumento`); el documento del líder se busca dentro de la organización del administrador autenticado. Las consultas de `LIDER` se limitan en el servidor a sus propios votantes.

`PUT /api/perfil/me` recibe nombres, apellidos, username y opcionalmente email y teléfono (el teléfono solo se aplica a líderes). Si email o teléfono se omiten, se conserva el valor actual; enviarlos vacíos los borra. Para cambiar la clave, envíe `nuevaClave`; basta con tener una sesión autenticada. Cambiar usuario o clave requiere iniciar sesión nuevamente con las credenciales actualizadas. El rol y el documento del líder no se pueden modificar desde este endpoint.

Al actualizar un líder con `PUT /api/lideres/{id}`, el administrador puede incluir `nuevaClave` (de 12 a 72 caracteres) para restablecer su acceso. Si se omite, la clave del líder no cambia. El endpoint solo permite gestionar líderes de la organización del administrador autenticado.

`POST /api/votantes/ocr/censo` recibe `multipart/form-data` con el campo `imagen` y un token Bearer. Acepta capturas PNG/JPEG de hasta 5 MB y extrae NUIP, departamento, municipio, puesto, dirección y mesa; no registra ni almacena la imagen o los datos. La respuesta incluye `textoDetectado` y una confianza estimada; siempre revise y corrija los campos antes de enviarlos al endpoint de registro. Envíe la captura recortada alrededor de la tabla para reducir lecturas adicionales. Para habilitar el OCR, instale los modelos Tesseract `spa.traineddata` y `eng.traineddata` en la carpeta `tessdata` de la aplicación, o configure `OCR_TESSDATA_PATH` con la ruta de esa carpeta. `OCR_LANGUAGES` permite ajustar los idiomas (por defecto `spa+eng`). Ejemplo: `curl -X POST http://localhost:8080/api/votantes/ocr/censo -H "Authorization: Bearer <token>" -F "imagen=@captura.png"`.

La importación acepta archivos `.csv` y `.xlsx` de hasta 5 MB. Requiere los encabezados `tipoDocumento`, `numeroDocumento`, `nombres`, `apellidos` y `mesaVotacion`; también admite `telefono`, `departamentoVotacion` (o `departamento`), `municipioVotacion` (o `municipio`), `puestoVotacion` (o `puesto`), `direccion`, `barrio`, `estado` y `observaciones`. Departamento, municipio, puesto y dirección identifican la ubicación del puesto de votación; no son datos del domicilio del votante. No se recopila email del votante. Los documentos de líderes y votantes son únicos dentro de la organización de un administrador y pueden repetirse en organizaciones distintas. Las rutas de validar, importar y descargar el reporte requieren el archivo multipart `archivo`; el administrador también debe enviar `liderId` y el líder autenticado importa exclusivamente para sí mismo, sin enviar ese parámetro. La importación devuelve errores identificados por fila; el reporte descarga las filas que no pasan la validación previa sin guardar votantes.

El alta y la actualización de votantes requieren `tipoDocumento`, `numeroDocumento`, `nombres`, `apellidos` y `mesaVotacion`; los demás datos de contacto y ubicación son opcionales.

`POST /api/chat` recibe `{"mensaje":"¿Cuántos votantes tengo?"}` con token Bearer. El asistente determinista consulta, según el usuario autenticado, totales de votantes y registros de hoy/semana/mes; conteos por cabecera, líder y estado; relaciones cabecera-líder; ubicaciones y próximos eventos. También responde preguntas sobre el dataset electoral: ganador y margen general, votos y porcentaje por partido, resultado histórico por cabecera, ranking de cabeceras por partido y resultados de todas las cabeceras. Para administradores compara el resultado histórico de un partido con los registros vigentes en cabeceras de su organización que se pudieron relacionar, y resume estados, diferencia aritmética, porcentaje de avance y cabeceras pendientes de revisar. El chat acepta expresiones equivalentes como `sede` por cabecera, `coordinador` por líder, `inscritos` o `personas registradas` por votantes, `agenda` o `actividades` por eventos y `datos de elecciones anteriores` por dataset/resultados históricos; también reconoce distintas formas de preguntar por cantidades, ubicaciones y comparaciones. Ejemplos: `¿Quién ganó en las elecciones pasadas y cuál fue la diferencia?`, `¿Cuántos votos obtuvo liberal en Principal?`, `¿En qué cabecera tuvo más votos conservador?`, `¿Cuántos posibles votantes llevo frente al partido liberal?`, `¿Qué cabeceras de mi organización no coinciden con el dataset?`. El emparejamiento usa primero nombre normalizado y luego la coordenada más cercana dentro de 5 km, sin reutilizar una cabecera histórica ya emparejada; la respuesta indica el método y la distancia. Revisa coincidencias por proximidad antes de tomar decisiones, pues no reemplazan códigos geográficos oficiales. Los registros organizativos no son votos ni indican preferencias de partido; el dataset contiene una sola elección y no permite predecir de forma fiable la siguiente. La afiliación partidaria no se almacena ni se infiere. El servidor obtiene identidad y alcance de la sesión, no acepta IDs o roles enviados en el mensaje, no usa un modelo externo ni ejecuta SQL generado por usuario; las métricas de toda la organización son solo para administradores.

`GET /api/ai/charts/municipio/{nombre}` y `POST /api/ai/charts/comparar` (cuerpo `{"municipios":["Centro","Riomar"]}`; entre 2 y 10 nombres) devuelven `type`, `title`, `labels` y `datasets` compatibles con Chart.js. `POST /api/ai/reports` recibe `{"municipio":"Centro"}` y genera un informe PDF; la respuesta contiene su `id` y `GET /api/ai/reports/{id}` descarga el archivo. Los informes se guardan en la base de datos y solo su propietario puede descargarlos. Los conteos se derivan de votantes vigentes almacenados, agrupados por los campos de texto municipio, puesto y mesa, dentro del ámbito del administrador o líder autenticado. El esquema actual no almacena población, sexo/género ni censo electoral oficial; ElectoMap AI no puede ofrecer esas cifras y no debe tratar el conteo de registros como estadística oficial. La estructura de herramientas permite incorporar RAG posteriormente, pero la ingesta de documentos y una base vectorial aún no están implementadas.
`GET /api/ai/charts/municipio/{nombre}` y `POST /api/ai/charts/comparar` (cuerpo `{"municipios":["Centro","Riomar"]}`; entre 2 y 10 nombres) devuelven `type`, `title`, `labels` y `datasets` compatibles con Chart.js. `POST /api/ai/reports` recibe `{"municipio":"Centro"}` y genera un informe PDF; la respuesta contiene su `id` y `GET /api/ai/reports/{id}` descarga el archivo. Los informes se guardan en la base de datos y solo su propietario puede descargarlos. Los conteos se derivan de votantes vigentes almacenados, agrupados por los campos de texto municipio, puesto y mesa, dentro del ámbito del administrador o líder autenticado. El esquema actual no almacena población, sexo/género ni censo electoral oficial; los conteos de registros no deben tratarse como estadísticas oficiales.
