# Manual de usuario y guía técnica – LogiTrack API

Este documento explica LogiTrack desde cero: qué es, cómo se usa y, para cada parte, **cómo funciona por dentro**.
No necesitas conocer el proyecto de antemano. Cada sección tiene dos bloques:

- **Qué hace / cómo se usa**: para quien solo quiere operar el sistema.
- **Cómo funciona por dentro**: para quien quiere entender la implementación.

---

## 1. Qué es LogiTrack

LogiTrack S.A. necesita llevar el control de sus **bodegas** (almacenes) y de los **productos** que hay en ellas, y
saber **quién movió qué y cuándo**. Esta aplicación es el *backend* que lo hace posible: un programa que
guarda los datos en una base de datos MySQL y los ofrece a través de una **API REST**.

Qué permite hacer:

| Necesidad | Parte de la aplicación |
|---|---|
| Registrar almacenes, categorías y productos | Catálogo (bodegas, categorías, productos) |
| Meter, sacar o trasladar mercancía | Movimientos (ENTRADA, SALIDA, TRANSFERENCIA) |
| Saber quién cambió qué, y qué valía antes | Auditoría automática |
| Ver qué se está agotando o qué se mueve más | Reportes y dashboard |
| Que solo entre gente autorizada | Seguridad con login y roles |

No tiene pantallas: se usa enviando peticiones con **Postman** o **Swagger**, y la aplicación responde con datos.

## 2. Glosario para empezar

| Término | Significado sencillo |
|---|---|
| **Backend** | La parte del sistema que guarda datos y aplica las reglas. No tiene interfaz visual. |
| **API REST** | Una forma de comunicarse con el backend usando direcciones web (URL) y verbos HTTP. |
| **Endpoint** | Una dirección concreta de la API, por ejemplo `GET /productos`. |
| **Verbo HTTP** | La acción: `GET` consultar, `POST` crear, `PUT` modificar, `DELETE` borrar. |
| **JSON** | El formato de texto en el que se envían y reciben los datos: `{"nombre": "Laptop"}`. |
| **Código de estado** | Número con el resultado: 200 OK, 201 creado, 400 datos mal, 401 sin sesión, 403 sin permiso, 404 no existe, 409 conflicto. |
| **Token (JWT)** | Una "credencial" temporal que recibes al iniciar sesión y envías en cada petición. |
| **Rol** | El perfil del usuario: `ADMIN` puede todo, `EMPLEADO` tiene permisos limitados. |
| **Stock** | Cantidad de unidades de un producto. |
| **Transacción** | Un grupo de cambios en la base de datos que se aplica completo o no se aplica nada. |

## 3. Cómo está construida (visión técnica general)

### 3.1 Tecnologías

Java 21, Spring Boot 3.5 (servidor web Tomcat embebido), Spring Data JPA con Hibernate (acceso a la base de datos),
MySQL, Spring Security con JWT, Jakarta Validation, Jackson (JSON) y springdoc (Swagger).

### 3.2 Arquitectura en capas

Cada petición atraviesa las mismas capas. Cada una tiene una única responsabilidad:

```
Cliente (Postman)
   │  HTTP + JSON
   ▼
Filtro de seguridad (JwtAuthFilter)      ← ¿trae token válido? ¿qué rol tiene?
   ▼
Controller                                ← recibe la petición, valida el JSON (@Valid), llama al servicio
   ▼
Service (interfaz + impl)                 ← reglas de negocio y transacción (@Transactional)
   ▼
Repository (Spring Data JPA)              ← consultas a la base de datos
   ▼
MySQL
```

| Paquete | Qué contiene |
|---|---|
| `controller` | Los endpoints REST. No contienen lógica de negocio. |
| `service` / `service/impl` | La interfaz de cada servicio y su implementación con las reglas. |
| `repository` | Interfaces que Spring convierte en consultas SQL. |
| `model` | Las entidades (una clase por tabla) y los enums (`Rol`, `TipoMovimiento`, `TipoOperacion`). |
| `dto/request`, `dto/response` | Objetos que definen exactamente qué JSON entra y sale (records de Java, terminan en `Dto`). |
| `mapper` | Convierte entidad ⇄ DTO a mano, para no exponer nunca la entidad directamente. |
| `security`, `config` | JWT, filtro, reglas de acceso por rol, configuración de Swagger. |
| `audit` | El mecanismo de auditoría automática. |
| `exception` | Excepciones propias y el manejador global de errores. |

**Por qué DTOs y no entidades:** la entidad `Usuario` tiene la contraseña; el DTO de respuesta no. Con DTOs se
controla qué campos se aceptan (un cliente no puede asignarse un `id` ni un `stock` que no corresponde) y qué se
devuelve, y se evitan ciclos y carga perezosa (*lazy loading*) al convertir a JSON.

### 3.3 La base de datos

Al arrancar, Spring ejecuta `schema.sql` (crea las tablas si no existen) y `data.sql` (inserta datos de prueba con
`INSERT IGNORE`, así que repetir el arranque no duplica nada). Hibernate está en modo `ddl-auto=none`: **no toca
el esquema**, solo lee y escribe datos.

| Tabla | Para qué sirve |
|---|---|
| `usuarios` | Cuentas: nombre, correo único, contraseña cifrada y rol |
| `bodegas` | Almacenes con nombre, ubicación, capacidad y encargado |
| `categorias` | Clasificación de productos (nombre único) |
| `productos` | Productos con su categoría, stock total y precio |
| `inventario_bodega` | Cuántas unidades de cada producto hay **en cada bodega** |
| `movimientos` | Cabecera de cada entrada/salida/transferencia |
| `detalle_movimiento` | Líneas de un movimiento: qué producto y cuántas unidades |
| `auditorias` | Historial automático de cambios |
| `refresh_tokens` | Tokens de renovación de sesión (guardados solo como hash) |

`productos.stock` es el **total** del producto. `inventario_bodega` reparte ese total por bodega. El sistema
mantiene ambos sincronizados al registrar movimientos.

## 4. Primer uso, paso a paso

Requisitos y arranque están en el `README.md`. Con la aplicación corriendo en `http://localhost:8080`:

1. **Importar Postman:** `docs/postman/LogiTrack.postman_collection.json` (Import > File).
2. **Variables:** en la colección, pestaña *Variables*, escribe `adminPassword`. Los usuarios de prueba y sus
   claves están en el comentario inicial de `src/main/resources/data.sql`. `baseUrl` ya apunta a `localhost:8080`.
3. **Iniciar sesión:** ejecuta *Auth > Login*. Guarda el token solo; el resto de peticiones ya lo envía.
4. **Explorar** en este orden: Categorías → Bodegas → Productos → Movimientos → Reportes → Auditorías.

Alternativa sin Postman: abre `http://localhost:8080/swagger-ui.html`, ejecuta `POST /auth/login`, copia el
`token` de la respuesta, pulsa **Authorize** y pégalo. Después puedes probar cualquier endpoint desde el navegador.

Las peticiones **Crear** de la colección guardan el `id` nuevo en una variable (`categoriaId`, `bodegaId`,
`productoId`, `movimientoId`) para que *Obtener*, *Actualizar* y *Eliminar* apunten a ese registro.

## 5. Seguridad: login, token y roles

### 5.1 Cómo se usa

| Endpoint | Qué hace |
|---|---|
| `POST /auth/login` | Recibe `email` y `password`. Devuelve `token`, `refreshToken` y datos del usuario |
| `POST /auth/register` | Crea una cuenta (`nombre`, `email`, `password` de 8 a 72 caracteres, `rol`) y la deja con sesión iniciada |
| `POST /auth/refresh` | Cambia un `refreshToken` por un par nuevo sin volver a escribir la contraseña |

Después de iniciar sesión, **todas** las demás peticiones llevan el encabezado:

```
Authorization: Bearer <token>
```

Solo `/auth/login`, `/auth/register`, `/auth/refresh` y la documentación Swagger son públicos. El resto responde 401
sin token válido.

| Rol | Puede |
|---|---|
| `ADMIN` | Todo: crear, editar y borrar catálogo; anular movimientos; consultar auditorías |
| `EMPLEADO` | Consultar el catálogo; registrar y consultar movimientos; ver reportes |

Un rol sin permiso recibe 403. Un token vencido o inválido recibe 401.

> El registro público deja elegir el rol, incluido ADMIN. Es una decisión para esta demostración académica;
> en un sistema real el rol lo asignaría un administrador.

### 5.2 Cómo funciona por dentro

**Contraseñas.** Nunca se guardan en claro: se cifran con **BCrypt** (un algoritmo lento y con sal aleatoria,
pensado para que sea inviable adivinar contraseñas). Al iniciar sesión, Spring compara la que envías con el hash.

**Token JWT.** Un JWT son tres partes (cabecera, datos y firma) codificadas en texto. Aquí los datos incluyen el
correo del usuario y la fecha de vencimiento (15 minutos). La firma se calcula con HMAC-SHA256 y el secreto
`JWT_SECRET`: si alguien cambia un solo carácter del token, la firma deja de coincidir y se rechaza. Por eso el
servidor **no necesita guardar sesiones** (es *stateless*): le basta con verificar la firma.

**Filtro.** `JwtAuthFilter` se ejecuta antes que cualquier controlador. Lee el encabezado `Authorization`, extrae
el correo del token, carga al usuario y, si el token es válido, lo registra en el contexto de seguridad de la
petición. Si no es válido simplemente no autentica, y Spring Security responde 401 más adelante con un JSON
(`SecurityErrorHandler`).

**Autorización por rol.** `SecurityConfig` declara qué rol puede llamar a qué ruta. Es la única fuente de verdad
de los permisos: ningún controlador comprueba roles por su cuenta.

**Refresh token con rotación.** Un token de acceso dura poco para limitar el daño si se filtra. Para no obligar a
escribir la contraseña cada 15 minutos existe el *refresh token*: una cadena aleatoria opaca (no es un JWT) de 7
días. Detalles de seguridad:

- En la base de datos solo se guarda su **hash SHA-256**, nunca el valor original.
- Cada refresh token sirve **una sola vez**: al usarlo se revoca y se entrega un par nuevo (*rotación*).
- Si alguien presenta uno **ya usado**, se asume que fue robado y se **revocan todas las sesiones** de ese usuario.

## 6. Catálogo: categorías, bodegas y productos

### 6.1 Cómo se usa

Los tres recursos tienen los mismos endpoints (cambia solo la ruta base `/categorias`, `/bodegas`, `/productos`):

| Acción | Endpoint | Quién |
|---|---|---|
| Listar | `GET /bodegas` | ADMIN, EMPLEADO |
| Ver uno | `GET /bodegas/{id}` | ADMIN, EMPLEADO |
| Crear | `POST /bodegas` | ADMIN |
| Modificar | `PUT /bodegas/{id}` | ADMIN |
| Borrar | `DELETE /bodegas/{id}` | ADMIN |

| Recurso | Campos | Reglas |
|---|---|---|
| Categoría | `nombre` (máx. 80), `descripcion` (opcional, máx. 255) | El nombre no se repite (409). No se borra si tiene productos (409) |
| Bodega | `nombre`, `ubicacion`, `capacidad`, `encargado` | Todos obligatorios; capacidad ≥ 1 |
| Producto | `nombre`, `categoriaId`, `stock`, `precio` | Stock ≥ 0; precio ≥ 0 con máximo 2 decimales; la categoría debe existir |

Ejemplo, crear un producto:

```http
POST /productos
Authorization: Bearer <token>
Content-Type: application/json

{ "nombre": "Taladro", "categoriaId": 4, "stock": 20, "precio": 150000.50 }
```

Respuesta `201 Created`:

```json
{ "id": 7, "nombre": "Taladro", "categoriaId": 4, "categoriaNombre": "Herramientas", "stock": 20, "precio": 150000.50 }
```

El `id` lo asigna la base de datos; no se envía.

### 6.2 Cómo funciona por dentro

1. El controlador recibe el JSON y lo convierte al DTO con **Jackson**. Si falta un campo o no cumple una regla
   (`@NotBlank`, `@Min`, `@Size`, `@Digits`…), `@Valid` lanza un error y responde 400 con la lista de campos fallidos
   **antes de llegar al servicio**.
2. El servicio (`@Transactional`) comprueba reglas que dependen de la base de datos: que la categoría exista, que el
   nombre no esté repetido, etc.
3. El *mapper* construye la entidad y el repositorio la guarda (`INSERT`/`UPDATE`).
4. Al borrar, si la base rechaza el `DELETE` por una clave foránea (por ejemplo, una bodega con movimientos), se
   captura `DataIntegrityViolationException` y se responde 409 con un mensaje claro en lugar de un error genérico.

Detalles de rendimiento: las relaciones son `LAZY` (no se cargan hasta que hacen falta) y las consultas de listado
usan `@EntityGraph` para traer la categoría **en la misma consulta**, evitando el problema N+1 (una consulta
extra por cada producto). `open-in-view` está desactivado, así que la carga de datos solo ocurre dentro del
servicio, nunca de forma accidental durante la serialización a JSON.

## 7. Movimientos de inventario

Es el corazón del sistema: cada vez que mercancía entra, sale o se traslada, se registra un movimiento.

### 7.1 Cómo se usa

| Tipo | Qué significa | Bodegas que se envían | Efecto |
|---|---|---|---|
| `ENTRADA` | Llega mercancía (compra, devolución) | solo `bodegaDestinoId` | Suma al destino |
| `SALIDA` | Sale mercancía (venta, merma) | solo `bodegaOrigenId` | Resta del origen |
| `TRANSFERENCIA` | Se traslada entre bodegas | `bodegaOrigenId` y `bodegaDestinoId` (distintas) | Resta del origen y suma al destino |

```http
POST /movimientos
{
  "tipo": "TRANSFERENCIA",
  "bodegaOrigenId": 1,
  "bodegaDestinoId": 2,
  "detalles": [ { "productoId": 3, "cantidad": 5 }, { "productoId": 4, "cantidad": 10 } ]
}
```

Un movimiento puede incluir varios productos (`detalles`). **El usuario no se envía**: el sistema toma el del
token. La fecha también la pone el servidor.

Reglas que el sistema hace cumplir (error 400 si no se cumplen):

- El tipo de movimiento exige exactamente las bodegas que le corresponden (ver tabla).
- Una transferencia no puede tener la misma bodega de origen y destino.
- En una SALIDA o TRANSFERENCIA, la bodega de origen debe tener **suficientes unidades de ese producto**.
- En una ENTRADA o TRANSFERENCIA, la bodega de destino no puede **superar su capacidad**.
- La cantidad debe ser mayor a 0 y la lista de productos no puede ir vacía.

Otras operaciones:

- `GET /movimientos`: lista del más reciente al más antiguo. Filtros opcionales: `tipo`, `bodegaId`, `productoId`.
- `GET /movimientos/{id}`: un movimiento con todas sus líneas.
- `POST /movimientos/{id}/anular` (solo ADMIN), con `{"motivo": "..."}`: revierte el movimiento.

**Los movimientos nunca se editan ni se borran.** Es un registro histórico; para corregir un error se **anula**
(queda marcado, con motivo, quién y cuándo) y se registra uno nuevo correcto.

### 7.2 Cómo funciona por dentro

**Todo en una transacción.** `crear` está anotado con `@Transactional`: guardar el movimiento, sus líneas y actualizar
el stock son una sola unidad. Si algo falla a mitad (por ejemplo, el tercer producto no tiene stock), la base de datos
deshace todo y nada queda a medias.

**Doble contabilidad de stock.** Cada línea actualiza dos sitios: `inventario_bodega` (unidades de ese producto en
esa bodega) y `productos.stock` (total). Una ENTRADA suma a ambos; una SALIDA resta de ambos; una TRANSFERENCIA
mueve unidades entre dos filas de inventario y deja el total igual.

**Concurrencia: bloqueos pesimistas.** ¿Qué pasa si dos usuarios sacan a la vez las últimas 5 unidades? Sin
protección, ambos leerían "hay 5", ambos restarían y el stock quedaría mal. Para evitarlo, antes de modificar una
fila el servicio la bloquea con `@Lock(PESSIMISTIC_WRITE)` (en SQL, `SELECT … FOR UPDATE`): la segunda transacción
espera a que la primera termine y entonces ve el valor ya actualizado. Se bloquean la bodega destino, cada producto
y cada fila de inventario.

**Evitar interbloqueos (deadlocks).** Dos transacciones que bloquean los mismos recursos en distinto orden pueden
esperarse mutuamente para siempre. Por eso el orden es siempre el mismo: productos ordenados por `id`, y en las
transferencias las filas de inventario por `id` de bodega.

**Anulación.** `anular` bloquea el movimiento (para que dos anulaciones simultáneas no reviertan dos veces), calcula
el movimiento **inverso** (ENTRADA→SALIDA desde la bodega destino; SALIDA→ENTRADA hacia el origen; TRANSFERENCIA→
TRANSFERENCIA en sentido contrario), lo aplica con las mismas validaciones y lo marca `anulado = true` con fecha,
usuario y motivo. Si revertir dejaría stock negativo o excedería una capacidad, la anulación se rechaza.

## 8. Auditoría automática

### 8.1 Cómo se usa

Cada vez que alguien **crea, modifica o borra** una bodega, categoría, producto, usuario, movimiento (con sus
líneas) o inventario, el sistema guarda un registro en `auditorias` con: operación (`INSERT`, `UPDATE`, `DELETE`),
fecha y hora, usuario, entidad, `id` afectado y los **valores antes y después**. No hay que hacer nada: es
automático. Solo los ADMIN pueden consultarla.

- `GET /auditorias`: lista con filtros opcionales combinables: `usuario`, `operacion`, `entidad` (por ejemplo
  `Producto`), `desde` y `hasta` (fechas `AAAA-MM-DD`, ambas incluidas), `pagina` (desde 0) y `tamano` (50 por
  defecto, máximo 200). Más reciente primero.
- `GET /auditorias/{id}`: un registro.

Ejemplo de registro, tras subir el stock de un producto de 25 a 30:

```json
{
  "id": 12, "operacion": "UPDATE", "fecha": "2026-12-13T17:14:15", "usuario": "admin@logitrack.com",
  "entidad": "Producto", "entidadId": 1,
  "valoresAnteriores": { "id": 1, "nombre": "Laptop", "stock": 25 },
  "valoresNuevos":     { "id": 1, "nombre": "Laptop", "stock": 30 }
}
```

Notas: un movimiento genera varios registros (el movimiento, cada línea, los productos y los inventarios
afectados); es lo esperado. Las contraseñas nunca se guardan en la auditoría. Un usuario que se registra sin sesión
queda auditado a nombre del correo que se registra.

### 8.2 Cómo funciona por dentro

Se apoya en los **callbacks del ciclo de vida de JPA** (`EntityListeners`):

1. Las entidades auditables extienden `EntidadAuditable`, que declara el listener `AuditoriaListener`.
2. Al **cargar** una entidad (`@PostLoad`) el listener toma una "foto" de sus campos (un `Map`).
3. Al **insertar** (`@PostPersist`), **actualizar** (`@PostUpdate`) o **borrar** (`@PostRemove`) llama al servicio de
   auditoría. En una actualización compara la foto de antes con la de ahora y **solo registra si algo cambió**.
4. El servicio convierte las dos fotos a JSON con **Jackson** (`ObjectMapper`) y las guarda como texto en la tabla.
   Al consultar, el JSON se devuelve como objeto, no como texto escapado.
5. Las fotos contienen solo valores simples (por ejemplo `productoId` en vez del producto completo): así no se
   disparan cargas perezosas ni ciclos entre entidades.

**Mismo destino que el cambio.** Dentro de un callback de JPA no es seguro volver a usar la base de datos, así que los
registros se acumulan durante la transacción y se escriben en `beforeCommit` (justo antes de confirmar, tras volcar
los cambios con `flush`). Resultado: la auditoría y el cambio se confirman **juntos o se deshacen juntos**. No
puede existir una auditoría de algo que no ocurrió, ni un cambio sin auditoría.

**Quién fue.** El usuario sale del contexto de seguridad de la petición. Si no hay sesión (caso del registro), usa el
correo de la cuenta creada.

## 9. Reportes y dashboard

### 9.1 Cómo se usa

Disponibles para cualquier usuario autenticado, solo lectura:

| Endpoint | Qué devuelve |
|---|---|
| `GET /reportes/stock-bajo` | Productos con stock menor a 10, de menor a mayor |
| `GET /reportes/movimientos?desde=2026-01-01&hasta=2026-12-31` | Movimientos del rango, ambas fechas incluidas (anulados incluidos, con su marca) |
| `GET /reportes/resumen` | Stock total por bodega y los 5 productos más movidos |
| `GET /reportes/dashboard` | Todo lo anterior más totales y los últimos 5 movimientos, con `generadoEn` |

El **dashboard** está pensado para una pantalla de control: no se guarda en caché (`Cache-Control: no-store`), así
que cada llamada devuelve datos recién calculados. Un botón "Actualizar" en un cliente solo tiene que volver a
llamar a `GET /reportes/dashboard`.

### 9.2 Cómo funciona por dentro

- **Stock por bodega:** una consulta JPQL con `LEFT JOIN` desde bodega hacia inventario, `SUM(cantidad)` y
  `GROUP BY`. El `LEFT JOIN` hace que una bodega vacía aparezca con 0 en lugar de desaparecer.
- **Más movidos:** `SUM` de cantidades de `detalle_movimiento` agrupado por producto, ordenado de mayor a menor y
  limitado a 5 con `Pageable`. Excluye movimientos anulados porque su efecto ya fue revertido.
- **Rango de fechas:** método derivado `findByFechaBetween…` (`BETWEEN` en SQL, extremos incluidos). La fecha final se
  convierte a las 23:59:59 para cubrir todo ese día.
- Las consultas devuelven DTOs directamente (`select new …Dto(...)`), sin cargar entidades completas.
- Los servicios de reportes son `@Transactional(readOnly = true)`, lo que permite a la base de datos optimizar.

## 10. Errores: qué significan y cómo se ven

Todos los errores tienen el mismo formato, venga de donde venga:

```json
{ "timestamp": "2026-12-13T10:15:30", "status": 404, "error": "Not Found",
  "message": "Bodega con id 9 no existe", "path": "/bodegas/9" }
```

| Código | Cuándo | Ejemplo de mensaje |
|---|---|---|
| 400 | Datos inválidos, JSON mal formado, parámetro inválido o regla de negocio incumplida | `Datos inválidos: capacidad: La capacidad debe ser mayor a 0` |
| 401 | Sin token, token vencido o credenciales incorrectas | `Autenticación requerida: envíe un token JWT válido` |
| 403 | El rol no permite la acción | `No tiene permisos para realizar esta acción` |
| 404 | El recurso no existe | `Producto con id 99 no existe` |
| 405 | Verbo HTTP no permitido en esa ruta | `El método PATCH no está permitido aquí` |
| 409 | Duplicado, registro en uso o movimiento ya anulado | `El movimiento 5 ya fue anulado` |
| 500 | Error inesperado | `Error interno del servidor` |

**Por dentro:** `GlobalExceptionHandler` (`@RestControllerAdvice`) captura las excepciones y las convierte en este
JSON. Los servicios lanzan excepciones propias (`ResourceNotFoundException`, `ConflictException`,
`ReglaNegocioException`…) y no saben nada de códigos HTTP. En un 500 el detalle técnico va **solo al log**; al cliente
nunca se le filtra información interna. Los 401 y 403 que ocurren en el filtro de seguridad, antes de llegar a los
controladores, los responde `SecurityErrorHandler` con el mismo formato.

## 11. Sobre el manejo de JSON (Jackson)

Jackson es la librería que convierte entre JSON y objetos Java. En LogiTrack:

- Las peticiones se convierten a *records* (`...RequestDto`) y se validan con Jakarta Validation.
- Los campos desconocidos se **rechazan** con 400 (`fail-on-unknown-properties=true`), para detectar errores
  de escritura en lugar de ignorarlos en silencio.
- Los campos nulos no se envían en las respuestas, y las fechas van en formato ISO-8601 (`2026-12-13T10:15:30`).
- La auditoría usa Jackson para guardar el estado de cada entidad como JSON y para devolverlo como objeto.

## 12. Problemas frecuentes

| Síntoma | Causa probable |
|---|---|
| La app no arranca: `Could not resolve placeholder 'JWT_SECRET'` | Falta el `.env` o la variable de entorno `JWT_SECRET` (mínimo 32 caracteres) |
| Error de conexión a MySQL | MySQL apagado o `DB_USER` / `DB_PASSWORD` incorrectos |
| 401 en todas las peticiones | Token vencido (dura 15 min): usa `/auth/refresh` o vuelve a hacer login |
| 403 al crear un producto | El usuario es EMPLEADO; usa uno ADMIN |
| `Unknown column` al arrancar | La base se creó con un esquema anterior: `DROP DATABASE logitrack;` y reinicia |
| 400 `Datos inválidos` | Revisa el mensaje: indica cada campo y qué regla incumple |

## 13. Limitaciones conocidas

- El registro público permite elegir el rol (solo demostración).
- Editar `stock` de un producto a mano (`PUT /productos/{id}`) no actualiza el inventario por bodega y puede
  desincronizar el total. Para cambiar existencias usa movimientos.
- No hay cierre de sesión (`/auth/logout`) ni limpieza automática de refresh tokens vencidos.
- La auditoría es de datos: no registra lecturas (`GET`).
