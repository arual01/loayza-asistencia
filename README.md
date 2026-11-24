# Asistencia Loayza

Control de asistencia antifraude para las 7 sedes de Podología Loayza.
Las trabajadoras marcan desde el celular con una foto; el sistema verifica, registra y
arma solo el cronograma semanal por sede.

- **App de marcación** (enlace global, sin login): `/`
- **Panel de administración** (ruta secreta + usuario y contraseña): `/<ADMIN_RUTA>`

Arquitectura de cuatro capas y los 15 patrones de diseño del curso: ver
[docs/ARQUITECTURA.md](docs/ARQUITECTURA.md). Guion de la exposición:
[docs/GUION-EXPOSICION.md](docs/GUION-EXPOSICION.md).

## Tecnología

Java 21 · Spring Boot 3.5 · PostgreSQL (Neon) · Flyway · Thymeleaf · Apache POI · Docker · Render

## Ejecutar en local

1. Java 21 instalado.
2. Copiar `.env.example` como `.env` y completar los valores.
3. `./mvnw spring-boot:run` (o `mvnw.cmd spring-boot:run` en Windows).
4. Abrir `http://localhost:8080` y el panel en `http://localhost:8080/<ADMIN_RUTA>`.

Para probar la cámara desde un celular hace falta HTTPS: `ejecutar-local.cmd` levanta la
app y un túnel de Cloudflare con una URL `https://…trycloudflare.com`.

Las tablas, los *stored procedures* y los datos iniciales se crean solos al arrancar
(Flyway, `src/main/resources/db/migration`).

## Desplegar en Render

1. *New → Blueprint* y elegir este repositorio (usa `render.yaml`).
2. Completar las variables: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `ADMIN_RUTA`,
   `ADMIN_USUARIO`, `ADMIN_CLAVE`.
3. Cada `git push` a `main` despliega solo.

## Pruebas

`./mvnw test` — casos de prueba de los patrones del modelo (State, Memento, Composite,
Decorator, Singleton, Prototype, Builder, geocerca).
