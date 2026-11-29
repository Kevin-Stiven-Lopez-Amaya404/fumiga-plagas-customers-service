# fumiga-plagas-customers-service

Microservicio **customers** de Fumiga Plagas (ADR-004). Clientes, sedes, contactos, planes, contratos y estaciones (con QR).

- **Puerto:** 8092 (`FUMIGA_CUSTOMERS_PORT`). La web y el móvil entran por el gateway en :8080 (`fumiga-plagas-infra`).
- **Rutas:** `/api/v1/customers/**`, `/api/v1/plans`, `/api/v1/sites/**`, `/api/v1/stations/**`
- **Base de datos:** esquema `customers`, migrado por [`fumiga-plagas-customers-db`](https://github.com/Kevin-Stiven-Lopez-Amaya404/fumiga-plagas-customers-db).
- **Contrato:** [`fumiga-plagas-contracts`](https://github.com/Kevin-Stiven-Lopez-Amaya404/fumiga-plagas-contracts).

## Estructura (DDD + hexagonal)
| Módulo | Qué contiene |
|---|---|
| `customers-core` | Dominio y casos de uso puros (un caso de uso por HU, puertos in/out). Sin Spring. |
| `customers-adapters` | Adaptadores: REST (in), JDBC y otros servicios (out), wiring del módulo. |
| `customers-app` | Arranque Spring Boot, seguridad (JWT) y `application.yml`. |
| `platform` | Filtro JWT, sobre de errores, outbox. Copia común a los 3 servicios. |

> shortcut: `platform` está copiado en cada servicio. Si cambia, cámbialo en los 3; cuando cambie seguido, publicarlo como librería (GitHub Packages).

## Arrancar
```bash
# 1. Postgres + migraciones + gateway: ver fumiga-plagas-infra
# 2. Variables de fumiga-plagas-infra/.env (FUMIGA_DB_PASSWORD, FUMIGA_JWT_SECRET, FUMIGA_CORS_ALLOWED_ORIGINS)
mvn -q install -DskipTests
mvn -pl customers-app spring-boot:run
```

## Pruebas
`mvn verify`. La CI las corre en cada PR.
