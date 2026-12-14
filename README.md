# 🏢 CoWorkHub

Aplicación web para gestionar una red de coworking: sedes, salas, equipamiento, servicios adicionales, planes de membresía, miembros y reservas.

El sistema:
- evita las reservas duplicadas, incluso con solicitudes simultáneas;
- controla las horas que consume cada miembro según su plan;
- aplica una regla uniforme para cobrar las cancelaciones;
- garantiza que cada usuario acceda solo a lo que le corresponde según su rol.

Tiene dos partes:
- **Backend**: API REST con Spring Boot.
- **Frontend**: HTML, CSS y JavaScript, servido por el mismo backend.

Los datos se guardan en **MySQL**.

## 👤 Integrantes

| Nombre | GitHub |
|---|---|
| Felipe Rojas | [@feli-droid](https://github.com/feli-droid) |

## 🛠️ Tecnologías

| Capa | Tecnología |
|---|---|
| Lenguaje | Java 21 |
| Framework | Spring Boot 4.1.3 (Web MVC, Data JPA, Validation, Security, Actuator) |
| Persistencia | Hibernate 7, MySQL 8.4 (`mysql-connector-j`) |
| Seguridad | Spring Security 7, JWT (jjwt 0.12.6), BCrypt |
| Documentación | springdoc-openapi 3.1.1 (Swagger UI) |
| Frontend | HTML5, CSS3, JavaScript (fetch API) |
| Pruebas | JUnit 6, Spring Test (MockMvc), Spring Security Test |
| Herramientas | Maven, Lombok, IntelliJ IDEA, DBeaver, Yaak / Postman |

## 📋 Requisitos previos

- **JDK 21**: `java -version` debe mostrar 21.
- **MySQL 8**, instalado o en Docker.
- **Git**.
- Maven no es necesario, porque el proyecto trae el wrapper `mvnw`.

## 🗄️ Preparar MySQL

Elige **una** de las dos opciones.

### Opción A: MySQL instalado

Entra como `root` (por consola o DBeaver) y ejecuta:

```sql
CREATE DATABASE coworkhub CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'coworkhub'@'%' IDENTIFIED BY 'coworkhub';
GRANT ALL PRIVILEGES ON coworkhub.* TO 'coworkhub'@'%';
FLUSH PRIVILEGES;
```

> En este equipo MySQL corre en el puerto **3307**. Si el tuyo usa el **3306**, cambia el puerto con la variable `DB_URL` (ver más abajo).

### Opción B: Docker

```bash
docker run -d --name coworkhub-mysql \
  -e MYSQL_DATABASE=coworkhub \
  -e MYSQL_USER=coworkhub \
  -e MYSQL_PASSWORD=coworkhub \
  -e MYSQL_ROOT_PASSWORD=root \
  -p 3307:3306 \
  -v coworkhub-datos:/var/lib/mysql \
  mysql:8.4
```

En Windows (PowerShell o CMD) escríbelo en una sola línea, sin las `\`. Espera a que `docker logs coworkhub-mysql` muestre `ready for connections`.

### Tablas y datos de prueba

No hay que crearlas a mano. Con `spring.jpa.hibernate.ddl-auto=create`, cada vez que arranca la aplicación Hibernate:
1. borra y crea las tablas;
2. ejecuta `src/main/resources/import.sql` con los datos de prueba.

Las fechas de las reservas se calculan a partir de hoy (`CURDATE()`).

Si quieres crear el esquema y los datos sin arrancar la aplicación, usa `src/main/resources/migration.sql`:

```bash
mysql -u root -p -P 3307 < src/main/resources/migration.sql
```

## ⚙️ Variables de entorno

Todas tienen un valor por defecto para desarrollo, así que el proyecto arranca sin definir ninguna.

| Variable | Para qué | Valor por defecto |
|---|---|---|
| `DB_URL` | URL de conexión JDBC | `jdbc:mysql://localhost:3307/coworkhub?...` |
| `DB_USERNAME` | Usuario de MySQL | `coworkhub` |
| `DB_PASSWORD` | Contraseña de MySQL | `coworkhub` |
| `JWT_SECRET` | Clave para firmar los JWT (**mínimo 32 caracteres**) | Clave de desarrollo |
| `TZ_NEGOCIO` | Zona horaria de las reglas (horarios, cancelaciones) | `America/Bogota` |
| `DDL_AUTO` | `create` recrea la base y carga `import.sql` en cada arranque; `update` conserva los datos | `create` |

Si `JWT_SECRET` tiene menos de 32 caracteres, la aplicación **no arranca**: lo valida un `@PostConstruct`.

Ejemplo en PowerShell, antes de ejecutar:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/coworkhub"
$env:JWT_SECRET = "una-clave-larga-y-secreta-de-al-menos-32-caracteres"
```

En producción, define siempre `JWT_SECRET` y `DB_PASSWORD` propios.

## 🚀 Instalación y ejecución

```bash
git clone https://github.com/feli-droid/coworkhub.git
cd coworkhub
```

**Backend** (con MySQL encendido):

```bash
./mvnw spring-boot:run          # Linux / macOS
.\mvnw spring-boot:run          # Windows
```

También puedes abrirlo en IntelliJ y ejecutar `CoworkhubApplication` (▶ Run).

**Frontend**: no requiere instalar nada. Lo sirve el mismo backend desde `src/main/resources/static`. Abre:

👉 **http://localhost:8080**

| Dirección | Qué es |
|---|---|
| http://localhost:8080 | Frontend (login) |
| http://localhost:8080/doc/swagger-ui.html | **Swagger UI** |
| http://localhost:8080/v3/api-docs | OpenAPI en JSON (copia en `docs/openapi.json`) |
| http://localhost:8080/actuator/health | Estado del servicio (RF-15) |

## 🔐 Roles

| Rol | Quién es | Qué puede hacer |
|---|---|---|
| **ADMIN** | Administrador del coworking | Todo. Es el único que crea, edita y elimina catálogos (sedes, salas, equipamiento, servicios y planes). |
| **RECEPTIONIST** | Recepción | Gestiona miembros (crear, suspender, activar, consumo). Crea reservas a nombre de cualquier miembro, las confirma, completa y cancela. Puede consultar los catálogos. |
| **MEMBER** | Cliente con plan | Consulta disponibilidad, reserva **a su nombre**, gestiona y cancela **sus** reservas y ve **su** consumo. Si pide datos de otro miembro recibe **403**. |

Sin token, o con un token alterado o vencido, la API responde **401**. Cada token **vence a los 60 minutos**.

## 👥 Usuarios de prueba

| Usuario | Contraseña | Rol | Quién es |
|---|---|---|---|
| `felix` | `felix123` | ADMIN | Félix, administrador del coworking (empleado, sin plan) |
| `val` | `val123` | RECEPTIONIST | Val, recepcionista (empleada, sin plan) |
| `ana` | `ana123` | MEMBER | Ana Gómez, miembro con plan Básico |
| `luis` | `luis123` | MEMBER | Luis Pérez, miembro con plan Profesional |

En `import.sql` las contraseñas están cifradas con BCrypt.

### Cómo obtener un token

```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"usuario":"felix","contrasena":"felix123"}'
```

Usa el `token` de la respuesta en el encabezado `Authorization: Bearer <token>`. En Swagger: botón **Authorize**.

## 🖥️ Frontend

| Página | Rol | Qué hace |
|---|---|---|
| Login | Todos | Inicia sesión y guarda el JWT |
| Disponibilidad | Todos | Busca salas libres por sede, fecha, horario, capacidad y equipamiento, y crea la reserva con servicios |
| Reservas | Todos | **MEMBER**: sus reservas y su consumo del mes. **Staff**: todas, con filtros, confirmar y completar. Todos: cancelar, ver el detalle y agregar o quitar servicios. |
| Miembros | ADMIN, RECEPTIONIST | Buscar, crear, suspender o activar y consumo mensual |
| Catálogos | Todos (solo ADMIN edita) | Sedes, salas, equipamiento, servicios y planes |

## 📐 Reglas de negocio implementadas

| Regla | Qué valida |
|---|---|
| RN-01 | Una sala no puede tener dos reservas que se crucen. Con solicitudes simultáneas se usa un bloqueo pesimista de la sala. |
| RN-02 / RN-03 | Horario válido y dentro de la apertura de la sede |
| RN-04 / RN-05 / RN-06 | Capacidad de la sala, miembro activo y máximo de reservas activas del plan |
| RN-07 | Costo: horas incluidas en el plan y descuento sobre el excedente |
| RN-08 | Cancelación: ≥ 24 h sin cargo; entre 24 h y 2 h, 50 % del costo de la sala; < 2 h, rechazada |
| RN-09 / RN-10 | Estados `PENDING → CONFIRMED → COMPLETED` (o `CANCELLED`). Los servicios solo se modifican en `PENDING`. |
| RN-11 / RN-12 | No hay duplicados y no se elimina nada que esté en uso |

Todos los errores responden con el mismo cuerpo:

```json
{"error": "La sala ya está reservada en ese horario", "codigo": "RN-01", "timestamp": "2026-12-14T16:00:00Z"}
```

## 🧪 Pruebas

### Pruebas automáticas: los 14 escenarios de aceptación

`src/test/java/com/coworkhub/AcceptanceScenariosTest.java` recorre los 14 escenarios contra la API completa (seguridad, MySQL e `import.sql`):
- Los escenarios 5, 6 y 7 fijan el **reloj** (`Clock`), así que dan el mismo resultado a cualquier hora.
- El escenario 13 lanza **dos hilos al mismo tiempo**.

```bash
.\mvnw test
```

Detén la aplicación antes: las pruebas recrean la base `coworkhub`.

### Colección Postman / Yaak

`docs/CoWorkHub.postman_collection.json` trae un request por escenario. Reinicia la API, ejecuta la carpeta **Login** y luego **Escenarios**, en orden.

### Concurrencia real (escenario 13)

```powershell
powershell -ExecutionPolicy Bypass -File docs\escenario13.ps1
```

Envía dos reservas idénticas al mismo tiempo: una responde `201` y la otra `409 RN-01`.

## 📸 Evidencias de funcionamiento

| # | Evidencia |
|---|---|
| 1 | Los 14 escenarios en verde (JUnit) |
| 2 | Swagger UI con el candado JWT |
| 3 | Login en el frontend |
| 4 | Disponibilidad y reserva creada |
| 5 | Panel de recepción (confirmar y completar) |
| 6 | Cancelación con cargo del 50 % |
| 7 | Error 409 RN-01 (horario ocupado) |
| 8 | Error 403 (un miembro consulta la reserva de otro) |
| 9 | Escenario 13 con el script de concurrencia |

![Pruebas](docs/evidencias/01-pruebas.png)
![Swagger](docs/evidencias/02-swagger.png)
![Login](docs/evidencias/03-login.png)
![Reserva](docs/evidencias/04-reserva.png)
![Recepción](docs/evidencias/05-recepcion.png)
![Cancelación](docs/evidencias/06-cancelacion.png)
![RN-01](docs/evidencias/07-rn01.png)
![403](docs/evidencias/08-403.png)
![Concurrencia](docs/evidencias/09-concurrencia.png)

## 📁 Estructura

```
coworkhub/
├── docs/
│   ├── openapi.json                       # Contrato OpenAPI exportado
│   ├── CoWorkHub.postman_collection.json  # 14 escenarios
│   ├── escenario13.ps1                    # Prueba de concurrencia
│   └── evidencias/                        # Capturas
├── src/main/java/com/coworkhub/
│   ├── config/          # Clock (@Primary / @Qualifier), PasswordEncoder, OpenAPI
│   ├── security/        # JWT, filtro, SecurityConfig, permisos por dueño
│   ├── presentation/    # Controladores, DTOs (records) y manejador de errores
│   ├── business/        # Servicios (interfaz + implementación) y excepciones
│   └── persistence/     # Entidades JPA, enums y repositorios
├── src/main/resources/
│   ├── static/          # Frontend (HTML, CSS, JS)
│   ├── application.properties
│   ├── import.sql       # Datos de prueba (los carga Hibernate)
│   └── migration.sql    # Esquema + datos para ejecutar a mano
└── src/test/java/com/coworkhub/
    └── AcceptanceScenariosTest.java
```