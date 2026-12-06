# HairCutStyle

HairCutStyle is a salon reservation application with a Next.js frontend and five
Spring Boot services: API Gateway, Catalog, Reservation, Availability (gRPC),
and Payment (SOAP).

## Run the full application with Docker Compose

From the project root, in PowerShell:

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
docker compose up --build
```

Open the frontend at <http://localhost:3000>. The API Gateway is available at
<http://localhost:8086>; Catalog, Reservation, and Payment are published on
ports 8080, 8085, and 8084. Availability's gRPC port is 9090. Change these host
ports and the payment simulation result in `.env`.

Compose starts Reservation after Catalog, Availability, and Payment report
healthy, then starts the Gateway and frontend after their dependencies are
healthy. Services use their Compose DNS names for internal calls. Four named
volumes persist the H2 databases across container restarts and `docker compose
down`; remove those volumes only when you intend to erase the local data.

The demo Catalog adds 15 sample services to the existing five and assigns local
photo paths. Set `CATALOG_SEED_DEMO_DATA=false` in `.env` to disable this seed.
Prices for the 15 added services are examples; confirm them with the salon.
Photo credits and the Pexels license link are in
`frontend/public/images/services/IMAGE-CREDITS.md`.

To stop the containers while keeping database volumes:

```powershell
docker compose down
```
