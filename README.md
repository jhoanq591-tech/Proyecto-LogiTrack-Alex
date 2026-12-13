# LogiTrack

Backend en Spring Boot para la gestión y auditoría de bodegas de LogiTrack S.A.:
bodegas, categorías, productos, movimientos de inventario, auditoría automática y
reportes, protegido con JWT.

## Requisitos

- Java 21
- Maven 3.9+
- MySQL 8+

## Configuración

Las credenciales se leen de variables de entorno (no se guardan en el repositorio):

| Variable | Descripción | Por defecto |
|---|---|---|
| `DB_URL` | URL JDBC de MySQL | `jdbc:mysql://localhost:3306/logitrack?...` |
| `DB_USER` | Usuario de MySQL | `root` |
| `DB_PASSWORD` | Contraseña de MySQL | vacía |
| `JWT_SECRET` | Secreto para firmar tokens (mínimo 32 caracteres) | **obligatoria** |
| `JWT_EXPIRATION_MS` | Vigencia del token de acceso en milisegundos | `900000` (15 min) |
| `JWT_REFRESH_EXPIRATION_MS` | Vigencia del refresh token en milisegundos | `604800000` (7 días) |

En IntelliJ: Run > Edit Configurations > Environment variables.

Alternativa más simple para desarrollo local: crear un archivo `.env` en la raíz del proyecto (ya está en `.gitignore`) con una línea por variable, por ejemplo `JWT_SECRET=...`. Una variable de entorno real tiene prioridad sobre el `.env`.

## Ejecutar

```bash
mvn spring-boot:run
```

Swagger UI: http://localhost:8080/swagger-ui.html

Manual de usuario: [docs/MANUAL_USUARIO.md](docs/MANUAL_USUARIO.md). Colección de Postman: `docs/postman/`.

## Estructura

```
src/main/java/com/logitrack/
├─ config/  security/  controller/  audit/  exception/
├─ dto/request  dto/response  mapper/  model/  repository/
└─ service  service/impl
```

La colección de Postman y el manual de usuario estarán en `docs/`.
