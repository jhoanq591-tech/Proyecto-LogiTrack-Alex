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

En Windows, seguir el [paso a paso para Windows](#paso-a-paso-windows). En Linux: instalar JDK 21, Maven 3.9+ y MySQL 8+ con su gestor de paquetes habitual.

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

## Paso a paso (Windows)

Usar **PowerShell** (no el símbolo del sistema).

### 1. Instalar las herramientas

**Java 21 (JDK):**

```powershell
winget install -e --id Microsoft.OpenJDK.21
```

**Maven 3.9 o superior:** descargar el «Binary zip archive» desde https://maven.apache.org/download.cgi, descomprimirlo (por ejemplo en `C:\Tools\apache-maven-3.9.x`) y añadir su carpeta `bin` a la variable `Path` (Inicio > «Editar las variables de entorno de esta cuenta» > `Path` > Nuevo). Con IntelliJ IDEA se puede usar el Maven que trae el propio programa y omitir este paso.

**MySQL 8 o superior:** instalar «MySQL Installer» desde https://dev.mysql.com/downloads/installer/ y elegir *MySQL Server*. Durante la instalación pide una contraseña para `root`: hay que recordarla (paso 3).

**Git:** si no está instalado, descargarlo desde https://git-scm.com/download/win.

Cerrar y volver a abrir PowerShell, y comprobar que Java y Maven usan la versión 21:

```powershell
java -version
mvn -v
```

Si `mvn -v` muestra otra versión de Java o pide `JAVA_HOME`, buscar la carpeta del JDK y definir la variable (sustituir el nombre por el que aparezca) y reabrir PowerShell:

```powershell
Get-ChildItem "C:\Program Files\Microsoft" -Filter "jdk-21*"
[Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Microsoft\jdk-21.x.x-hotspot", "User")
```

Comprobar que el servicio de MySQL está en marcha:

```powershell
Get-Service *mysql*
```

Si aparece `Stopped`, iniciarlo con `Start-Service <Nombre>` desde un PowerShell abierto como administrador.

### 2. Clonar el repositorio

```powershell
git clone https://github.com/jhoanq591-tech/Proyecto-LogiTrack-Alex.git
cd Proyecto-LogiTrack-Alex
```

### 3. Configurar el secreto JWT y la contraseña de MySQL

Crear el archivo `.env` en la raíz del proyecto (donde está `pom.xml`; ya está en `.gitignore`):

```powershell
$bytes = New-Object byte[] 48
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
Set-Content -Path .env -Value "JWT_SECRET=$([Convert]::ToBase64String($bytes))" -Encoding ascii
```

Añadir la contraseña de `root` que se eligió al instalar MySQL:

```powershell
Add-Content -Path .env -Value "DB_PASSWORD=su_clave" -Encoding ascii
```

No crear el archivo con `>`: en Windows PowerShell 5 lo guarda en UTF-16 y la aplicación no lo lee bien.

### 4. Ejecutar las pruebas (opcional)

```powershell
mvn test
```

### 5. Arrancar la aplicación

```powershell
mvn spring-boot:run
```

Al arrancar se crean la base `logitrack`, las tablas y los datos de prueba. Debe aparecer `Started LogiTrackApplication`. La API queda en http://localhost:8080.

### 6. Probar

Igual que en macOS: Swagger en http://localhost:8080/swagger-ui.html o Postman con `docs/postman/LogiTrack.postman_collection.json`. En IntelliJ IDEA: File > Open, elegir la carpeta del proyecto, fijar Java 21 en Project Structure y ejecutar `LogiTrackApplication`.

### Problemas frecuentes en Windows

| Síntoma | Causa |
|---|---|
| `mvn` no se reconoce como comando | La carpeta `bin` de Maven no está en el `Path`, o falta reabrir PowerShell |
| Maven usa otra versión de Java o pide `JAVA_HOME` | Definir `JAVA_HOME` con la carpeta del JDK 21 (paso 1) |
| `Could not resolve placeholder 'JWT_SECRET'` | El `.env` no existe, está fuera de la raíz del proyecto o se creó con `>` |
| `Access denied for user 'root'` o error de conexión a MySQL | Servicio detenido o `DB_PASSWORD` incorrecta en el `.env` |
| `Port 8080 was already in use` | Otro programa usa el puerto: añadir `SERVER_PORT=8081` al `.env` |
| `Unknown column` al arrancar | La base se creó con un esquema anterior: borrarla (`DROP DATABASE logitrack;` desde MySQL Workbench o `mysql.exe`) y reiniciar |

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
