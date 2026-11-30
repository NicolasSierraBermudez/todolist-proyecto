# todolist — API REST de Pedidos

API REST desarrollada con **Spring Boot** para la gestión de **categorías, productos y pedidos**, con autenticación y autorización mediante **JWT**. Los pedidos toman los precios directamente del catálogo y el servidor calcula subtotal, descuento (10 % para usuarios VIP) y total. La documentación interactiva de la API está disponible con **Swagger UI**, y el proyecto incluye un **frontend web** en HTML + CSS + JavaScript (carpeta `frontend/`).

---

## Tecnologías

| Tecnología | Uso |
|---|---|
| **Java 21** | Lenguaje |
| **Spring Boot 4** | Framework (Web MVC, Data JPA, Validation, Security) |
| **Gradle** (wrapper incluido) | Construcción y dependencias |
| **PostgreSQL / MySQL** | Base de datos relacional (se incluyen ambos drivers) |
| **Spring Security + OAuth2 Resource Server** | Autenticación JWT (HS256) y roles |
| **springdoc-openapi (Swagger UI)** | Documentación de la API |
| **Lombok** | Reducción de código repetitivo |
| **JUnit 5 + MockMvc + H2** | Tests de integración (sin necesidad de BD real) |
| **HTML5 + CSS3 + JavaScript (vanilla)** | Frontend web que consume la API con `fetch` |

---

## Estructura del proyecto

```
todolist/
├── build.gradle / settings.gradle / gradlew
├── .env.example                      # Plantilla de variables de entorno
├── frontend/                         # Interfaz web (HTML + CSS + JavaScript)
│   ├── index.html                    # Login/registro, navegación y secciones
│   ├── style.css                     # Estilos
│   └── app.js                        # Lógica: fetch a la API, JWT en localStorage
└── src/
    ├── main/
    │   ├── java/cp/campus/todolist/
    │   │   ├── TodolistApplication.java     # Clase principal
    │   │   ├── config/
    │   │   │   ├── AdminInitializer.java    # Crea el usuario ADMIN inicial
    │   │   │   ├── CorsConfig.java          # Orígenes/métodos CORS
    │   │   │   ├── OpenApiConfig.java       # Swagger + esquema bearerAuth
    │   │   │   └── SecurityConfig.java      # JWT, roles y reglas de acceso
    │   │   ├── controller/                  # Auth, Categoria, Producto, Pedido
    │   │   ├── dto/                         # Records de request/response
    │   │   ├── entity/                      # Categoria, Producto, Pedido, DetallePedido, Usuario, Rol
    │   │   ├── exceptions/                  # ApiExceptionHandler (ProblemDetail)
    │   │   ├── repository/                  # Repositorios Spring Data JPA
    │   │   └── service/                     # Lógica de negocio + JwtService + AuthService
    │   └── resources/application.properties
    └── test/
        ├── java/cp/campus/todolist/         # Tests de integración
        └── resources/application.properties # Config de tests (H2 en memoria)
```

### Modelo de datos

- **Categoria** 1 — N **Producto**
- **Usuario** 1 — N **Pedido**
- **Pedido** 1 — N **DetallePedido** (cascade + orphanRemoval)
- **DetallePedido** N — 1 **Producto** (guarda el precio unitario al momento de la compra)
- **Rol**: `CLIENTE` (por defecto al registrarse) o `ADMIN`

---

## Configuración y ejecución

### Requisitos

- JDK 21
- Una base de datos PostgreSQL o MySQL creada y accesible

### 1. Variables de entorno

Copia la plantilla y completa tus valores (el archivo `.env` está en `.gitignore` y **nunca** debe subirse al repositorio):

```bash
cp .env.example .env
```

| Variable | Descripción | Ejemplo |
|---|---|---|
| `DB_URL` | URL JDBC de la base de datos | `jdbc:postgresql://localhost:5432/todolist` o `jdbc:mysql://localhost:3306/todolist` |
| `DB_USER` | Usuario de la BD | `postgres` |
| `DB_PASSWORD` | Contraseña de la BD | — |
| `JWT_SECRET_BASE64` | Clave HMAC en Base64 (mínimo 32 bytes) | generar con `openssl rand -base64 32` |
| `TIME_EXPIRATION` | Duración del token en segundos (1 – 3600) | `900` |
| `CORS_ALLOWED_ORIGINS` | Orígenes permitidos separados por coma | `http://localhost:4200,http://localhost:5173` |
| `ADMIN_NOMBRE` | (Opcional) Nombre del admin inicial | `Administrador` |
| `ADMIN_EMAIL` | (Opcional) Correo del admin inicial | `admin@midominio.com` |
| `ADMIN_PASSWORD` | (Opcional) Contraseña del admin inicial (mín. 12 caracteres) | — |

> El registro público siempre crea usuarios con rol `CLIENTE`. Para poder crear categorías y productos define `ADMIN_EMAIL` y `ADMIN_PASSWORD`: al arrancar, si ese correo no existe, se crea un usuario `ADMIN`.

`application.properties` importa automáticamente el `.env` de la raíz del proyecto (`spring.config.import=optional:file:./.env[.properties]`) y usa `spring.jpa.hibernate.ddl-auto=update`, por lo que las tablas se crean/actualizan solas.

### 2. Ejecutar

```bash
# Linux / macOS
./gradlew bootRun

# Windows
gradlew.bat bootRun
```

La API queda disponible en `http://localhost:8080`.

### 3. Tests y build

```bash
./gradlew test     # tests de integración con H2 en memoria (no requieren .env)
./gradlew build    # genera build/libs/todolist-0.0.1-SNAPSHOT.jar
java -jar build/libs/todolist-0.0.1-SNAPSHOT.jar
```

### 4. Documentación Swagger

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Haz login, copia el `accessToken` y pégalo en el botón **Authorize** (esquema `bearerAuth`).

---

## Frontend (carpeta `frontend/`)

Interfaz web hecha con **HTML, CSS y JavaScript puro** (sin frameworks ni dependencias) que consume esta API.

### Funcionalidades

- **Login y registro** de usuarios; el token JWT se guarda en `localStorage` y la sesión se mantiene al recargar la página (expira según `TIME_EXPIRATION`).
- Las secciones se **muestran u ocultan** según haya sesión iniciada, y los controles de administración (crear, editar, eliminar) solo aparecen para el rol `ADMIN` (leído del token).
- **Categorías:** listar, crear, editar y eliminar.
- **Productos:** listar con su categoría, filtrar por categoría, crear, editar y eliminar.
- **Pedidos:** armar un pedido seleccionando productos y cantidades, confirmar y ver el detalle (subtotal, descuento y total que calcula el servidor). El `CLIENTE` ve *sus* pedidos y el `ADMIN` ve todos y puede eliminarlos.
- Los errores de la API (`ProblemDetail`) se muestran como mensajes legibles (por ejemplo, el `409` al borrar una categoría con productos).

### Cómo usarlo

1. Arranca el backend (`./gradlew bootRun`, puerto `8080`).
2. Sirve la carpeta `frontend/` con cualquier servidor estático, por ejemplo:
   ```bash
   cd frontend
   python3 -m http.server 3000
   ```
   También sirve la extensión *Live Server* de VS Code (puerto `5500`).
3. Agrega ese origen a `CORS_ALLOWED_ORIGINS` en el `.env` y reinicia el backend:
   ```
   CORS_ALLOWED_ORIGINS=http://localhost:3000,http://127.0.0.1:5500
   ```
4. Abre `http://localhost:3000` en el navegador.

La URL de la API se configura en la primera línea de `frontend/app.js`:

```js
const API_BASE_URL = "http://localhost:8080/api";
```

> Para crear categorías y productos necesitas iniciar sesión con el usuario administrador definido en `ADMIN_EMAIL` / `ADMIN_PASSWORD`.

---

## Endpoints

Todas las rutas (excepto registro, login y Swagger) requieren el header `Authorization: Bearer <token>`.

### Autenticación — `/api/auth` (público)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/registro` | Registra un usuario `CLIENTE` → `201` |
| POST | `/api/auth/login` | Devuelve `{ accessToken, tokenType, expiresIn }` |

### Categorías — `/api/categorias`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/api/categorias` | CLIENTE, ADMIN | Listar categorías |
| GET | `/api/categorias/{id}` | CLIENTE, ADMIN | Buscar por ID |
| POST | `/api/categorias` | ADMIN | Crear categoría → `201` |
| PUT | `/api/categorias/{id}` | ADMIN | Actualizar categoría |
| DELETE | `/api/categorias/{id}` | ADMIN | Eliminar (`409` si tiene productos) |

### Productos — `/api/productos`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| GET | `/api/productos` | CLIENTE, ADMIN | Listar productos |
| GET | `/api/productos/{id}` | CLIENTE, ADMIN | Buscar por ID |
| GET | `/api/productos/categoria/{categoriaId}` | CLIENTE, ADMIN | Listar por categoría |
| POST | `/api/productos` | ADMIN | Crear producto → `201` |
| PUT | `/api/productos/{id}` | ADMIN | Actualizar producto |
| DELETE | `/api/productos/{id}` | ADMIN | Eliminar (`409` si está en pedidos) |

### Pedidos — `/api/pedidos`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| POST | `/api/pedidos` | CLIENTE, ADMIN | Crear pedido para el usuario autenticado → `201` |
| GET | `/api/pedidos/mios` | CLIENTE, ADMIN | Pedidos del usuario autenticado |
| GET | `/api/pedidos/{id}` | CLIENTE, ADMIN | Ver pedido (el cliente solo ve los suyos) |
| GET | `/api/pedidos` | ADMIN | Listar todos los pedidos |
| DELETE | `/api/pedidos/{id}` | ADMIN | Eliminar pedido |

### Ejemplos de cuerpo (JSON)

```json
// POST /api/auth/registro
{ "nombre": "Ana", "email": "ana@correo.com", "password": "ClaveSegura123" }

// POST /api/categorias
{ "nombre": "Bebidas" }

// POST /api/productos
{ "nombre": "Agua", "precio": 2.50, "categoriaId": 1 }

// POST /api/pedidos
{ "detalles": [ { "productoId": 1, "cantidad": 3 } ] }
```

Los errores se devuelven en formato **ProblemDetail** (RFC 9457): `400` datos inválidos, `401` no autenticado / credenciales inválidas, `403` sin permisos, `404` no encontrado, `409` conflicto.

---

## Autor

**Nicolás Sierra Bermúdez** — [github.com/NicolasSierraBermudez](https://github.com/NicolasSierraBermudez)
