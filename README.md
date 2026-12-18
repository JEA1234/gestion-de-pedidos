# Reto Técnico Back End

API Gateway + Order Service + Inventory Service + OAuth 2.0 (Keycloak)

Autor: Jeanpier Quispe Santisteban

## Arquitectura

```
Postman ──> API Gateway :8080 ──> Order Service :8081 ──> order-db
                 │                      │ WebClient
                 │                      v
                 └──────────────> Inventory Service :8082 ──> inventory-db

Keycloak :8180  (emite los JWT)
```

| Componente | Responsabilidad |
|---|---|
| API Gateway | Único punto público de la API. Valida el JWT, enruta y propaga `X-Trace-Id`. Sin reglas de negocio. |
| Order Service | Pedidos, estados e historial. Base de datos propia. |
| Inventory Service | Productos, stock y disponibilidad. Base de datos propia. |
| Keycloak | Servidor de autenticación (OAuth 2.0 / OpenID Connect). |

**Tecnologías:** Java 21, Spring Boot 3.5, WebFlux, Spring Cloud Gateway, Spring Security, Spring Data R2DBC,
PostgreSQL 16, Lombok, MapStruct, AOP, Logback, springdoc-openapi, JUnit 5 y Docker.

## Cómo ejecutar

Requisito: Docker con Docker Compose.

```bash
docker compose up --build
```

Keycloak tarda entre 30 y 60 segundos en estar listo. El realm `reto` se importa solo desde `keycloak/realm-reto.json`.

| URL | Uso |
|---|---|
| http://localhost:8080 | API (Gateway) |
| http://localhost:8080/swagger-ui.html | Documentación OpenAPI de ambos servicios |
| http://localhost:8180 | Keycloak (consola: `admin` / `admin`) |

Los microservicios y las bases de datos no publican puertos: solo son accesibles dentro de la red de Docker.
Keycloak se publica únicamente para obtener el token.

## Autenticación

```bash
curl -X POST http://localhost:8180/realms/reto/protocol/openid-connect/token \
  -d grant_type=password -d client_id=reto-client \
  -d username=tester -d password=tester123
```

Usar el `access_token` en cada petición: `Authorization: Bearer <token>`.
En Swagger UI se pega en el botón **Authorize**.

## Endpoints

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/orders` | Registrar un pedido |
| GET | `/api/orders` | Listar pedidos |
| GET | `/api/orders/{id}` | Consultar un pedido |
| GET | `/api/orders/{id}/status` | Consultar el estado |
| GET | `/api/orders/{id}/history` | Consultar el historial |
| PATCH | `/api/orders/{id}/cancel` | Cancelar un pedido |
| GET | `/api/inventory/products` | Listar productos |
| GET | `/api/inventory/products/{id}` | Consultar un producto |

Crear pedido:

```json
{ "items": [ { "productId": 1, "quantity": 1 } ] }
```

Los endpoints `availability`, `reserve` y `release` de inventario son internos y el Gateway no los expone.

## Flujo y estados

1. El pedido se registra en `PENDING`.
2. Order Service consulta disponibilidad y reserva el stock en Inventory Service.
3. Si hay stock pasa a `CONFIRMED`; si no, pasa a `FAILED` y se responde `STOCK_INSUFFICIENT`.

| Desde | Puede pasar a |
|---|---|
| PENDING | CONFIRMED, FAILED, CANCELLED |
| CONFIRMED | CANCELLED (devuelve el stock) |
| CANCELLED, FAILED | (estados finales) |

Cada cambio queda en el historial con su fecha, motivo y `traceId`.

## Errores

```json
{ "timestamp": "...", "status": 409, "code": "STOCK_INSUFFICIENT", "message": "...", "traceId": "..." }
```

| HTTP | code |
|---|---|
| 400 | `INVALID_DATA` |
| 401 | `TOKEN_INVALID` |
| 404 | `ORDER_NOT_FOUND`, `PRODUCT_NOT_FOUND`, `NOT_FOUND` |
| 409 | `STOCK_INSUFFICIENT`, `INVALID_TRANSITION` |
| 500 | `INTERNAL_ERROR` |
| 503 | `SERVICE_UNAVAILABLE` |
| 504 | `GATEWAY_TIMEOUT` |

## Trazabilidad

El Gateway recibe o genera `X-Trace-Id`, lo propaga a los servicios (también en la llamada de Order a Inventory),
lo devuelve en la respuesta y lo incluye en los logs de Logback y en los errores.

```bash
docker compose logs api-gateway order-service inventory-service
```

## Pruebas

**Postman:** importar `postman/reto-collection.json` y `postman/reto-environment.json`, elegir el entorno
**Reto - Local** y ejecutar la colección completa en orden.

**Unitarias (JUnit 5)**, desde la carpeta de cada servicio:

```bash
docker run --rm -v "${PWD}:/app" -w /app maven:3.9-eclipse-temurin-21 mvn -B test
```

## Decisiones de diseño

- **Máquina de estados** en `OrderStatus`: las transiciones válidas están en un solo lugar.
- **Actualización condicional del estado** (`WHERE status = :currentStatus`): evita cancelaciones duplicadas concurrentes.
- **Puerto y adaptador** (`InventoryClient` / `InventoryWebClient`): el servicio de pedidos no depende de HTTP (inversión de dependencias).
- **Repository** y **mappers** para separar persistencia, dominio y respuesta.
- **AOP** (`LoggingAspect`) para el logging transversal de la capa de servicio.
- **Seguridad:** el JWT se valida en el Gateway y también en Order Service, que guarda el usuario (`preferred_username`) en el pedido. Inventory Service solo es accesible dentro de la red interna de Docker.


## Detener

```bash
docker compose down      # conserva los datos
docker compose down -v   # borra los datos
```
