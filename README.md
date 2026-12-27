<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="frontend/gestion-neumaticos/public/logo-dark.svg" />
  <img src="frontend/gestion-neumaticos/public/logo-light.svg" alt="Logo Gestión de Activos Neumáticos" width="96" />
</picture>

# Gestión de Activos Neumáticos

**Aplicación Web para la Gestión del Ciclo de Vida de Activos Neumáticos**
para una empresa de transporte y logística.

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring Modulith](https://img.shields.io/badge/Spring%20Modulith-2.2-6DB33F?logo=spring&logoColor=white)](https://spring.io/projects/spring-modulith)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-4169E1?logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Flyway](https://img.shields.io/badge/Flyway-migraciones-CC0200?logo=flyway&logoColor=white)](https://flywaydb.org/)

[![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-6-3178C6?logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
[![Vite](https://img.shields.io/badge/Vite-8-646CFF?logo=vite&logoColor=white)](https://vite.dev/)
[![Tailwind CSS](https://img.shields.io/badge/Tailwind%20CSS-4-06B6D4?logo=tailwindcss&logoColor=white)](https://tailwindcss.com/)
[![shadcn/ui](https://img.shields.io/badge/shadcn%2Fui-Base%20UI-000000?logo=shadcnui&logoColor=white)](https://ui.shadcn.com/)

[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)](https://docs.docker.com/compose/)
[![Grafana](https://img.shields.io/badge/Grafana-observabilidad-F46800?logo=grafana&logoColor=white)](https://grafana.com/)
[![Cloudflare](https://img.shields.io/badge/Cloudflare-deploy-F38020?logo=cloudflare&logoColor=white)](https://www.cloudflare.com/)
[![License: MIT](https://img.shields.io/badge/Licencia-MIT-yellow.svg)](LICENSE)

</div>

---

## 📖 ¿Qué es?

**Gestión de Activos Neumáticos** es una aplicación web que permite a una empresa de transporte y logística controlar **todo el ciclo de vida de sus neumáticos**: desde la compra hasta la baja, pasando por el montaje en las unidades, el almacenamiento en depósitos y los envíos a reparación o recapado.

Cada neumático es un activo con historia propia. La aplicación registra cada movimiento como un evento trazable, para saber en todo momento **dónde está, en qué estado se encuentra y qué le pasó**, y así tomar mejores decisiones de mantenimiento y costos.

> [!NOTE]
> Este proyecto forma parte del **Proyecto Final de Carrera** de **Ingeniería en Sistemas de Información** de la **Universidad Tecnológica Nacional, Facultad Regional Santa Fe (UTN FRSF)**.

## ✨ ¿Qué hace?

| Módulo | Funcionalidades |
|---|---|
| 🛞 **Neumáticos** | Alta y búsqueda de neumáticos, ficha con datos técnicos, situación operativa y **historial completo de eventos** (compra, montaje, desmontaje, envío a stock, envío a reparación). |
| 🚛 **Unidades de transporte** | Registro de unidades con su configuración de ejes; asignación y desasignación de neumáticos por posición. |
| 🏭 **Almacenamiento** | Centros de almacenamiento y consulta del stock de neumáticos por centro. |
| 🔧 **Reparación** | Servicios de reparación y envío de neumáticos a reparación (hombros, recapado, vulcanizado, otros). |
| 👷 **Conductores y proveedores** | Catálogos de conductores y proveedores con sus domicilios. |
| 👥 **Usuarios y roles** | Tres niveles de acceso — **Administrador**, **Editor** y **Lector** — aplicados en la interfaz, en la API y en la base de datos. |
| 🕵️ **Auditoría** | Registro de quién creó, modificó o dio de baja cada entidad y cuándo. |

**Además:** modo claro/oscuro, interfaz en español e inglés, diseño responsive con navegación móvil e instalable como PWA.

## 🛠️ Tecnologías

<table>
<tr>
<td valign="top" width="33%">

### Backend
- **Java 21** + **Spring Boot 4.2**
- **Spring Modulith** (monolito modular)
- Spring Security + **JWT** (OAuth2 Resource Server)
- Spring Data JPA + **PostgreSQL 18**
- **Flyway** (migraciones)
- MapStruct · Lombok
- springdoc-openapi (Swagger)
- JUnit 5 · Mockito · Testcontainers · JaCoCo

</td>
<td valign="top" width="33%">

### Frontend
- **React 19** + **TypeScript**
- **Vite 8**
- **Tailwind CSS 4** + shadcn/ui (Base UI)
- TanStack Query · TanStack Table
- React Router 7
- React Hook Form + Zod
- Zustand · Axios
- i18next (es / en)

</td>
<td valign="top" width="33%">

### Infraestructura
- **Docker** + Docker Compose
- nginx (sin privilegios)
- Grafana · Prometheus · Loki · Alloy
- GitHub Actions (CI)
- release-please (versionado)
- Dependabot
- Cloudflare (Workers + Tunnel)

</td>
</tr>
</table>

### 🔐 Seguridad

Autenticación con JWT y hash de contraseñas **Argon2id**, límite de intentos de login, revocación de tokens al cerrar sesión, autorización por rol en cada endpoint y **Row Level Security** en PostgreSQL con roles de mínimo privilegio. El detalle está en [`docs/Seguridad/seguridad.md`](docs/Seguridad/seguridad.md).

## 📂 Estructura del repositorio

```text
gestion-activos-neumaticos/
├── backend/gestion-neumaticos/    # API REST (Spring Boot)
├── frontend/gestion-neumaticos/   # SPA (React + Vite)
├── infra/                         # Init de PostgreSQL y configuración de observabilidad
├── docs/                          # Arquitectura, dominio, seguridad, despliegue
├── compose.yaml                   # Entorno local completo
└── compose.deploy.yaml            # Override para staging / producción
```

---

## 🚀 Levantar el proyecto en local

### 1. Requisitos previos

| Herramienta | Versión | ¿Para qué? |
|---|---|---|
| [Git](https://git-scm.com/) | cualquiera reciente | Clonar el repositorio |
| [Docker Desktop](https://www.docker.com/products/docker-desktop/) (Docker Engine + Compose v2.24+) | 29.x / Compose 5.x | **Obligatorio.** Levanta base de datos, backend y frontend |
| [Node.js](https://nodejs.org/) + npm | **24.18** (npm 12) | Solo para desarrollar el frontend fuera de Docker |
| [Java JDK](https://adoptium.net/) | **21** | Solo para desarrollar o testear el backend fuera de Docker (Maven viene incluido con `./mvnw`) |
| [OpenSSL](https://www.openssl.org/) | cualquiera | Generar el secreto JWT (viene con Git Bash) |

> [!TIP]
> Si solo querés **usar** la aplicación, alcanza con **Git** y **Docker**: todo lo demás corre dentro de los contenedores.

### 2. Clonar el repositorio

```bash
git clone https://github.com/niclesanti/gestion-activos-neumaticos.git
cd gestion-activos-neumaticos
```

### 3. Configurar el archivo `.env`

El proyecto lee su configuración de un archivo `.env` en la raíz, que **no se versiona**. Partí de la plantilla [`.env.example`](.env.example), que documenta cada variable:

```bash
cp .env.example .env
```

Después completá los valores. Los más importantes:

| Variable | Descripción |
|---|---|
| `DB_NAME` | Nombre de la base de datos |
| `DB_USER` / `DB_PASSWORD` | Superusuario de PostgreSQL (solo para inicializar el contenedor) |
| `DB_OWNER_USER` / `DB_OWNER_PASSWORD` | Dueño de la base, sin superusuario; corre las migraciones |
| `DB_APP_PASSWORD` | Contraseña del rol `gn_app`, la única credencial que usa el backend |
| `JWT_SECRET` | Secreto para firmar los tokens: **base64 de al menos 32 bytes aleatorios** |
| `FLYWAY_LOCATIONS` | En local debe incluir `filesystem:/flyway/sql/seed-dev` para cargar los usuarios de prueba |
| `SPRING_PROFILES_ACTIVE` | `dev` en local |
| `FRONTEND_URL` | Origen permitido por CORS (`http://localhost:3000`) |
| `VITE_API_URL` | URL de la API para el frontend (`http://localhost:8080`) |
| `PGADMIN_EMAIL` / `PGADMIN_PASSWORD` | Acceso a pgAdmin (opcional) |

Para generar el `JWT_SECRET`:

```bash
openssl rand -base64 32
```

> [!WARNING]
> Nunca subas el `.env` al repositorio ni reutilices estas credenciales en producción. Para staging/producción los secretos se montan como archivos (ver [`docs/deploy/decisiones-despliegue.md`](docs/deploy/decisiones-despliegue.md)).

### 4. Levantar los servicios

Con Docker Desktop corriendo, desde la raíz del proyecto:

```bash
docker compose up -d --build
```

Esto levanta, en orden:

1. 🐘 **postgres** — la base de datos (espera a estar sana).
2. 🗃️ **migraciones** — aplica las migraciones de Flyway y los datos de prueba, y termina.
3. ☕ **backend** — la API, una vez que las migraciones terminaron bien.
4. ⚛️ **frontend** — la aplicación web servida por nginx.

Podés seguir el arranque con `docker compose logs -f backend`.

### 5. Acceder

| Servicio | URL |
|---|---|
| 🌐 **Aplicación web** | http://localhost:3000 |
| ⚙️ API REST | http://localhost:8080 |
| 📚 Swagger UI (perfil `dev`) | http://localhost:8080/swagger-ui.html |
| 🐘 pgAdmin (opcional) | http://localhost:5050 — con `docker compose --profile herramientas up -d` |
| 📊 Grafana (opcional) | http://localhost:3001 — con `docker compose --profile observabilidad-local up -d` |

### 👤 Usuarios de prueba

Al levantar el proyecto en local **ya hay usuarios cargados**, uno por cada nivel de acceso, para que puedas entrar directamente:

| Usuario | Contraseña | Rol |
|---|---|---|
| `victoria.administrador` · `santiago.administrador` | `Admin.1234` | Administrador — acceso total |
| `victoria.editor` · `santiago.editor` | `Editor.1234` | Editor — gestiona todo salvo usuarios y auditoría |
| `victoria.lector` · `santiago.lector` | `Lector.1234` | Lector — solo consulta |

> [!IMPORTANT]
> Estos usuarios se cargan **solo en desarrollo**. En producción no existen, y el backend se niega a arrancar si alguno conserva su contraseña por defecto.

### 🧹 Comandos útiles

```bash
docker compose ps                 # estado de los servicios
docker compose logs -f backend    # logs del backend
docker compose down               # detener todo
docker compose down -v            # detener y borrar la base (empezar de cero)
```

### 💻 Desarrollo fuera de Docker (opcional)

<details>
<summary><b>Frontend con recarga en caliente</b></summary>

```bash
cd frontend/gestion-neumaticos
npm install
npm run dev        # http://localhost:5173
```

Para que la API acepte ese origen, poné `FRONTEND_URL=http://localhost:5173` en el `.env` y recreá el backend (`docker compose up -d backend`).

Otros scripts: `npm run lint`, `npm run typecheck`, `npm run build` (necesita `VITE_API_URL`).

</details>

<details>
<summary><b>Backend desde el IDE o la terminal</b></summary>

```bash
docker compose up -d postgres
cd backend/gestion-neumaticos
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev   # mvnw.cmd en Windows
```

Exportá antes las variables del `.env`: en perfil `dev` el backend corre las migraciones por su cuenta como `DB_OWNER_USER`.

Tests (requieren Docker, usan Testcontainers):

```bash
./mvnw test       # todos los tests
./mvnw verify     # tests + cobertura mínima del 85 % (JaCoCo)
```

</details>

---

## 👩‍💻👨‍💻 Autores

<table>
<tr>
<td align="center"><b>Santiago Nicle</b></td>
<td align="center"><b>Victoria Meichtry</b></td>
</tr>
</table>

<div align="center">

**Proyecto Final de Carrera — Ingeniería en Sistemas de Información**
Universidad Tecnológica Nacional · Facultad Regional Santa Fe (UTN FRSF)

Distribuido bajo licencia [MIT](LICENSE).

</div>
