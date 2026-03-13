# ApiSensilla

API reactiva sencilla de gestion de tareas, construida con Spring WebFlux, R2DBC y PostgreSQL. El proyecto queda listo para ejecutarse localmente con Docker y para desplegarse en Google Cloud Run conectando una instancia de Cloud SQL PostgreSQL.

## Stack

- Java 17
- Spring Boot + WebFlux
- Spring Data R2DBC
- PostgreSQL 16
- Flyway para migraciones
- Docker multi-stage
- Google Cloud Run + Artifact Registry + Cloud SQL

## Endpoints

- `GET /`
- `GET /actuator/health`
- `GET /api/tasks`
- `GET /api/tasks?status=PENDING`
- `GET /api/tasks/{id}`
- `POST /api/tasks`
- `PUT /api/tasks/{id}`
- `DELETE /api/tasks/{id}`

## Ejecucion local

1. Copia `.env.example` a `.env`.
2. Levanta la API y Postgres:

```bash
docker compose up --build
```

3. Prueba:

```bash
curl http://localhost:8080/actuator/health
```

## Despliegue en Google Cloud

Arquitectura recomendada:

- Cloud Run para ejecutar el contenedor
- Artifact Registry para almacenar la imagen
- Cloud SQL PostgreSQL como base de datos
- Serverless VPC Access para conectar Cloud Run con la IP privada de Cloud SQL
- Secret Manager para credenciales de base de datos

### 1. Crear proyecto y habilitar APIs

```bash
gcloud config set project PROJECT_ID
gcloud services enable run.googleapis.com artifactregistry.googleapis.com sqladmin.googleapis.com secretmanager.googleapis.com vpcaccess.googleapis.com cloudbuild.googleapis.com
```

### 2. Crear Artifact Registry

```bash
gcloud artifacts repositories create apisensilla-repo --repository-format=docker --location=us-central1
```

### 3. Crear Cloud SQL PostgreSQL

```bash
gcloud sql instances create apisensilla-db ^
  --database-version=POSTGRES_16 ^
  --cpu=1 ^
  --memory=3840MB ^
  --region=us-central1 ^
  --network=default ^
  --no-assign-ip
```

```bash
gcloud sql databases create taskdb --instance=apisensilla-db
gcloud sql users create apisensilla_user --instance=apisensilla-db --password=TU_PASSWORD_SEGURA
```

Obtiene la IP privada:

```bash
gcloud sql instances describe apisensilla-db --format="value(ipAddresses.ipAddress)"
```

### 4. Crear secretos

```bash
echo -n "apisensilla_user" | gcloud secrets create apisensilla-db-user --data-file=-
echo -n "TU_PASSWORD_SEGURA" | gcloud secrets create apisensilla-db-password --data-file=-
```

### 5. Crear VPC Connector

```bash
gcloud compute networks vpc-access connectors create apisensilla-connector ^
  --region=us-central1 ^
  --network=default ^
  --range=10.8.0.0/28
```

### 6. Construir y subir la imagen

```bash
gcloud builds submit --config cloudbuild.yaml --substitutions _IMAGE=us-central1-docker.pkg.dev/PROJECT_ID/apisensilla-repo/apisensilla:latest
```

### 7. Desplegar en Cloud Run

Opcion directa por CLI:

```bash
gcloud run deploy apisensilla ^
  --image us-central1-docker.pkg.dev/PROJECT_ID/apisensilla-repo/apisensilla:latest ^
  --region us-central1 ^
  --platform managed ^
  --allow-unauthenticated ^
  --port 8080 ^
  --vpc-connector apisensilla-connector ^
  --vpc-egress private-ranges-only ^
  --set-env-vars SPRING_PROFILES_ACTIVE=prod,DB_HOST=CLOUD_SQL_PRIVATE_IP,DB_PORT=5432,DB_NAME=taskdb ^
  --set-secrets DB_USER=apisensilla-db-user:latest,DB_PASSWORD=apisensilla-db-password:latest
```

Opcion por manifiesto:

1. Edita `deploy/cloudrun-service.yaml`.
2. Reemplaza `PROJECT_ID`, `REGION`, `CONNECTOR_NAME` y `CLOUD_SQL_PRIVATE_IP`.
3. Aplica:

```bash
gcloud run services replace deploy/cloudrun-service.yaml --region us-central1
```

### 8. Verificar despliegue

```bash
gcloud run services describe apisensilla --region us-central1 --format="value(status.url)"
curl https://TU_URL/actuator/health
```

## Consideraciones para evitar fallos en despliegue

- Cloud Run usa el puerto de la variable `PORT`; la app ya lo respeta.
- Flyway corre al iniciar usando JDBC contra la misma base PostgreSQL.
- La API expone `liveness` y `readiness` para Cloud Run.
- Docker arranca con perfil `prod`.
- El contenedor no depende de archivos locales externos.
- La conexion a Cloud SQL esta pensada por IP privada para evitar incompatibilidades de sockets Unix con R2DBC.

## Postman

- Coleccion: `postman/ApiSensilla.postman_collection.json`
- JSON de rutas: `postman/routes.json`
