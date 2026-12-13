# Manual de usuario – LogiTrack API

Guía para usar la API de LogiTrack S.A. con Postman (o con Swagger). Es un backend: no tiene pantallas;
todo se hace enviando peticiones HTTP que devuelven JSON.

## 1. Puesta en marcha

1. Tener Java 21, Maven y MySQL en marcha (ver `README.md`).
2. Definir la variable de entorno `JWT_SECRET` (mínimo 32 caracteres) y, si aplica, `DB_USER` / `DB_PASSWORD`.
3. Ejecutar `mvn spring-boot:run`. Al arrancar se crean las tablas (`schema.sql`) y los datos de prueba (`data.sql`).
4. La API queda en `http://localhost:8080`. La documentación interactiva está en `http://localhost:8080/swagger-ui.html`.

> Si la base `logitrack` se creó con una versión anterior del esquema, bórrela y deje que se recree:
> `DROP DATABASE logitrack;`

## 2. Usar Postman

1. Importe `docs/postman/LogiTrack.postman_collection.json` (Import > File).
2. En la colección, pestaña **Variables**, escriba `adminPassword` (los usuarios de prueba están en el comentario
   al inicio de `src/main/resources/data.sql`). `baseUrl` ya apunta a `http://localhost:8080`.
3. Ejecute **Auth > Login**. Guarda solo el `token` y el `refreshToken`; el resto de peticiones ya lo envían.
4. Las peticiones **Crear** guardan el `id` creado en una variable (`categoriaId`, `bodegaId`, `productoId`,
   `movimientoId`) para que **Obtener**, **Actualizar** y **Eliminar** apunten a ese registro.

Orden sugerido para una prueba completa: Categorías > Bodegas > Productos > Movimientos > Reportes > Auditorías.

## 3. Autenticación y roles

Todos los endpoints exigen el encabezado `Authorization: Bearer <token>`, salvo `/auth/login`,
`/auth/register`, `/auth/refresh` y la documentación Swagger.

| Endpoint | Qué hace |
|---|---|
| `POST /auth/login` | Recibe `email` y `password`; devuelve `token` (15 min), `refreshToken` (7 días) y datos del usuario |
| `POST /auth/register` | Crea un usuario (`nombre`, `email`, `password` de 8 a 72 caracteres, `rol`) y devuelve sus tokens |
| `POST /auth/refresh` | Cambia un `refreshToken` por un par nuevo. Cada refresh token sirve **una sola vez** |

Cuando el token vence (respuesta 401), pida uno nuevo con `/auth/refresh`. Si se reutiliza un refresh token ya
usado, el sistema asume que fue robado y cierra todas las sesiones de ese usuario: hay que volver a hacer login.

> El registro público permite elegir el rol, incluido ADMIN. Es una decisión para esta demostración académica;
> en producción el rol debería asignarlo un administrador.

| Rol | Puede |
|---|---|
| `ADMIN` | Todo: crear, editar y borrar bodegas, categorías y productos; anular movimientos; consultar auditorías |
| `EMPLEADO` | Consultar bodegas, categorías y productos; registrar y consultar movimientos; ver reportes |

Un rol insuficiente devuelve 403.

## 4. Catálogo

`GET/POST /bodegas`, `GET/PUT/DELETE /bodegas/{id}` y lo mismo para `/categorias` y `/productos`.
Consultar lo puede hacer cualquier rol; crear, editar y borrar, solo ADMIN.

| Recurso | Campos | Reglas |
|---|---|---|
| Bodega | `nombre`, `ubicacion`, `capacidad`, `encargado` | Todos obligatorios; capacidad ≥ 1 |
| Categoría | `nombre`, `descripcion` (opcional) | El nombre no se repite. No se borra si tiene productos (409) |
| Producto | `nombre`, `categoriaId`, `stock`, `precio` | Stock ≥ 0; precio ≥ 0 con hasta 2 decimales; la categoría debe existir |

`stock` del producto es el total. El reparto por bodega lo lleva el sistema a partir de los movimientos, por eso
conviene registrar los cambios de existencias como movimientos y no editando el stock a mano.

## 5. Movimientos de inventario

`POST /movimientos` registra un movimiento a nombre del usuario del token (no se envía en el cuerpo).

| Tipo | Bodegas a enviar | Efecto |
|---|---|---|
| `ENTRADA` | solo `bodegaDestinoId` | Suma al destino |
| `SALIDA` | solo `bodegaOrigenId` | Resta del origen |
| `TRANSFERENCIA` | `bodegaOrigenId` y `bodegaDestinoId`, distintas | Resta del origen y suma al destino |

```json
{
  "tipo": "TRANSFERENCIA",
  "bodegaOrigenId": 1,
  "bodegaDestinoId": 2,
  "detalles": [ { "productoId": 3, "cantidad": 5 } ]
}
```

El sistema rechaza (400) un movimiento si no hay existencias suficientes en la bodega de origen o si la bodega
destino superaría su capacidad. Todo se aplica junto o no se aplica nada.

- `GET /movimientos` lista del más reciente al más antiguo; filtros opcionales `tipo`, `bodegaId`, `productoId`.
- `GET /movimientos/{id}` muestra un movimiento con sus productos.
- `POST /movimientos/{id}/anular` (solo ADMIN) con `{"motivo": "..."}`: revierte el stock y marca el movimiento como
  anulado. No se borra ni se edita ningún movimiento. Anular dos veces devuelve 409.

## 6. Reportes y dashboard

Disponibles para cualquier usuario autenticado.

| Endpoint | Contenido |
|---|---|
| `GET /reportes/stock-bajo` | Productos con stock menor a 10 |
| `GET /reportes/movimientos?desde=2026-01-01&hasta=2026-12-31` | Movimientos del rango, ambas fechas incluidas (`AAAA-MM-DD`) |
| `GET /reportes/resumen` | Stock total por bodega y los 5 productos más movidos (sin contar movimientos anulados) |
| `GET /reportes/dashboard` | Resumen + totales + stock bajo + últimos 5 movimientos + `generadoEn` |

El dashboard se calcula en cada llamada y no se guarda en caché. "Actualizar" es volver a llamar a
`GET /reportes/dashboard`.

## 7. Auditoría (solo ADMIN)

Cada creación, modificación o borrado de bodegas, categorías, productos, usuarios, movimientos (con sus líneas) e
inventario por bodega queda registrado automáticamente, con fecha, usuario, entidad y los valores antes y después.
Se guarda en la misma transacción que el cambio: si el cambio falla, no queda auditoría.

- `GET /auditorias`: filtros opcionales `usuario`, `operacion` (`INSERT`, `UPDATE`, `DELETE`), `entidad`
  (por ejemplo `Producto`), `desde`, `hasta` (fechas `AAAA-MM-DD`, incluidas), `pagina` (desde 0) y `tamano`
  (por defecto 50, máximo 200). Más reciente primero.
- `GET /auditorias/{id}`: un registro.

Los campos `valoresAnteriores` y `valoresNuevos` son objetos JSON. Un registro de usuario nuevo queda a nombre del
correo que se registra. Las contraseñas nunca se guardan en la auditoría.

Un solo movimiento genera varios registros (el movimiento, cada línea, el producto y el inventario afectados);
es lo esperado.

## 8. Errores

Todos los errores tienen la misma forma:

```json
{
  "timestamp": "2026-12-13T10:15:30",
  "status": 404,
  "error": "Not Found",
  "message": "Bodega con id 9 no existe",
  "path": "/bodegas/9"
}
```

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos (el mensaje lista cada campo), JSON mal formado, parámetro inválido o regla de negocio incumplida (stock insuficiente, capacidad, rango de fechas invertido) |
| 401 | Falta el token, está vencido o es inválido; credenciales incorrectas |
| 403 | El rol no permite la acción |
| 404 | El recurso no existe |
| 405 | Método HTTP no permitido en esa ruta |
| 409 | Duplicado, registro en uso (por ejemplo, borrar una bodega con movimientos) o movimiento ya anulado |
| 500 | Error interno; el detalle queda solo en el log del servidor |

## 9. Sobre el manejo de JSON (Jackson)

Spring Boot usa la librería Jackson para convertir entre JSON y objetos Java. En LogiTrack:

- Las peticiones se convierten a *records* (`...RequestDto`) y se validan con Jakarta Validation. Los campos que
  no existen en el DTO se rechazan con 400.
- Las fechas se escriben en formato ISO-8601, no como números.
- La auditoría usa Jackson para guardar el estado de cada entidad como JSON en una columna de texto y para
  devolverlo como objeto en `GET /auditorias`.

## 10. Problemas frecuentes

| Síntoma | Causa probable |
|---|---|
| La app no arranca y menciona `JWT_SECRET` | Falta la variable o tiene menos de 32 caracteres |
| Error de conexión a MySQL | MySQL apagado o `DB_USER` / `DB_PASSWORD` incorrectos |
| 401 en todas las peticiones | Token vencido: use `/auth/refresh` o vuelva a hacer login |
| 403 al crear un producto | El usuario es EMPLEADO; use uno ADMIN |
| `Unknown column` al arrancar | La base se creó con un esquema anterior: bórrela y reinicie |
