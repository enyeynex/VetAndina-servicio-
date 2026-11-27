# VetAndina · servicio de citas

Servicio REST de práctica para el **Examen Parcial U2** de Desarrollo de Aplicaciones Móviles. Cumple el mismo contrato que el servicio del examen, para ensayar la app Android antes del examen real.

- Kotlin + Spring Boot 4.0.7 · Java 21
- Sin base de datos: las citas y los tokens viven en memoria. Al reiniciar vuelven las 5 citas de ejemplo de hoy.

## Levantarlo (un solo comando)

```powershell
.\mvnw spring-boot:run
```

Queda en `http://localhost:8080`. Desde el emulador de Android se llega con **`http://10.0.2.2:8080`**.

Comprobación rápida (debe responder 401):

```powershell
curl.exe http://localhost:8080/api/citas
```

## Usuarios de prueba

| Usuario | Clave | Rol | Privilegios |
|---|---|---|---|
| recepcion | Recepcion123 | RECEPCION | CITA_LISTAR, CITA_CREAR |
| veterinario | Veterinario123 | VETERINARIO | CITA_LISTAR, CITA_CREAR, CITA_ATENDER |

## Rutas

| Método | Ruta | Token | Qué hace |
|---|---|---|---|
| POST | `/auth/login` | No | Devuelve `token`, `rol` y `expiraEn`. Cuerpo: `usuario` y `clave`. |
| GET | `/api/citas?fecha=YYYY-MM-DD` | Sí · CITA_LISTAR | Citas de esa fecha. Sin `fecha`, las de hoy. |
| POST | `/api/citas` | Sí · CITA_CREAR | Registra una cita. 400 si la fecha ya pasó. |
| PUT | `/api/citas/{id}/atender` | Sí · CITA_ATENDER | Marca la cita como atendida. 403 para RECEPCION. |

Reglas: RN-01 sin token → **401**; RN-02 sin privilegio → **403**; RN-03 fecha anterior a hoy → **400** con `campo`.

## Ejemplos con curl (PowerShell)

```powershell
# Login
curl.exe -X POST http://localhost:8080/auth/login -H "Content-Type: application/json" -d '{\"usuario\":\"recepcion\",\"clave\":\"Recepcion123\"}'

# Lista de hoy (pega el token)
curl.exe http://localhost:8080/api/citas -H "Authorization: Bearer <token>"

# 400: cita en el pasado
curl.exe -X POST http://localhost:8080/api/citas -H "Authorization: Bearer <token>" -H "Content-Type: application/json" -d '{\"mascota\":\"Toby\",\"especie\":\"PERRO\",\"duenio\":\"Carla\",\"fecha_hora\":\"2020-01-01T10:00\",\"motivo\":\"Vacuna\"}'

# 403: RECEPCION intenta atender
curl.exe -X PUT http://localhost:8080/api/citas/41/atender -H "Authorization: Bearer <token>"
```

Cuerpo de `POST /api/citas`: `mascota`, `especie`, `duenio`, `fecha_hora` (`AAAA-MM-DDTHH:MM`) y `motivo`.

## Ensayar el 401 (token vencido)

```powershell
.\mvnw spring-boot:run "-Dspring-boot.run.arguments=--app.token.expira-segundos=60"
```

El token vence al minuto: la app debe borrar el token y volver al login.

## Celular real

Desde un celular usa la IP de la PC (`ipconfig`) y abre el puerto 8080 en el firewall de Windows (PowerShell como administrador):

```powershell
New-NetFirewallRule -DisplayName 'VetAndina 8080' -Direction Inbound -Protocol TCP -LocalPort 8080 -Action Allow
```

## Pruebas

```powershell
.\mvnw test
```

8 pruebas con MockMvc, una por regla del contrato.
