# LogiTrack

Backend en Spring Boot para la gestión y auditoría de bodegas de LogiTrack S.A.:
bodegas, categorías, productos, movimientos de inventario, auditoría automática y
reportes, protegido con JWT.

Este repositorio contiene **solo el backend**. Se prueba con Postman o Swagger.

- Java 21 · Spring Boot 3.5 · Spring Security + JWT · JPA/Hibernate · MySQL · Swagger (OpenAPI 3)

## Paso a paso (macOS)

### 1. Instalar las herramientas

```bash
brew install openjdk@21 maven mysql
sudo ln -sfn "$(brew --prefix openjdk@21)/libexec/openjdk.jdk" /Library/Java/JavaVirtualMachines/openjdk-21.jdk
echo 'export JAVA_HOME="$(/usr/libexec/java_home -v 21)"' >> ~/.zshrc
source ~/.zshrc
brew services start mysql
```

Comprobar que Java y Maven usan la versión 21:

```bash
java -version && mvn -v
```

En Windows o Linux: instalar JDK 21, Maven 3.9+ y MySQL 8+ con su gestor de paquetes habitual.

### 2. Clonar el repositorio

```bash
git clone https://github.com/jhoanq591-tech/Proyecto-LogiTrack-Alex.git
cd Proyecto-LogiTrack-Alex
```

### 3. Configurar el secreto JWT

El secreto no se guarda en el repositorio. Crear un archivo `.env` en la raíz (ya está en `.gitignore`):

```bash
echo "JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')" > .env
```

Si MySQL tiene contraseña de `root`, añadirla al mismo archivo: `DB_PASSWORD=su_clave`.
Con una instalación nueva de MySQL (usuario `root` sin contraseña) no hace falta.

### 4. Ejecutar las pruebas (opcional)

```bash
mvn test
```

### 5. Arrancar la aplicación

```bash
mvn spring-boot:run
```

Al arrancar se crean la base `logitrack`, las tablas (`schema.sql`) y los datos de prueba (`data.sql`).
Debe aparecer `Started LogiTrackApplication`. La API queda en http://localhost:8080.

### 6. Probar

- **Swagger:** http://localhost:8080/swagger-ui.html. Hacer login en `POST /auth/login`, copiar el `token` y pegarlo en «Authorize».
- **Postman:** importar `docs/postman/LogiTrack.postman_collection.json`, escribir `adminPassword` en las variables de la colección y ejecutar **Auth > Login**; las demás peticiones usan el token solas.
- Los usuarios de prueba (ADMIN y EMPLEADO) y sus claves están en el comentario inicial de `src/main/resources/data.sql`.

### En IntelliJ IDEA

1. File > Open y elegir la carpeta del proyecto (la que contiene `pom.xml`).
2. File > Project Structure > Project > SDK: Java 21.
3. Con el `.env` creado, ejecutar `LogiTrackApplication` con el botón Run.

### Problemas frecuentes

| Síntoma | Causa |
|---|---|
| `Could not resolve placeholder 'JWT_SECRET'` | Falta el archivo `.env` o la variable de entorno |
| Error de conexión a MySQL | MySQL apagado (`brew services start mysql`) o `DB_PASSWORD` incorrecta |
| `Unknown column` al arrancar | La base se creó con un esquema anterior: `mysql -u root -e "DROP DATABASE logitrack;"` y reiniciar |
| Maven usa Java 27 u otra versión | Falta `JAVA_HOME` apuntando a Java 21 (paso 1) |

## Configuración

Variables (de entorno o del archivo `.env`; una variable de entorno real tiene prioridad):

| Variable | Descripción | Por defecto |
|---|---|---|
| `DB_URL` | URL JDBC de MySQL | `jdbc:mysql://localhost:3306/logitrack?...` |
| `DB_USER` | Usuario de MySQL | `root` |
| `DB_PASSWORD` | Contraseña de MySQL | vacía |
| `JWT_SECRET` | Secreto para firmar tokens (mínimo 32 caracteres) | **obligatoria** |
| `JWT_EXPIRATION_MS` | Vigencia del token de acceso en milisegundos | `900000` (15 min) |
| `JWT_REFRESH_EXPIRATION_MS` | Vigencia del refresh token en milisegundos | `604800000` (7 días) |
| `SERVER_PORT` | Puerto HTTP | `8080` |

## Documentación

- [Manual de usuario](docs/MANUAL_USUARIO.md): roles, endpoints, reportes, auditoría y errores.
- Colección de Postman: `docs/postman/`.

## Estructura

```
src/main/java/com/logitrack/
├─ config/  security/  controller/  audit/  exception/
├─ dto/request  dto/response  mapper/  model/  repository/
└─ service  service/impl
```
