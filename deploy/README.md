# Deployment — ExploreNEXT

Production deployment assets for the 5 Spring Boot services + observability stack.

```
deploy/
├── docker-compose.prod.yml     # full stack (services + postgres/redis/mongo + prom/grafana)
├── .env.prod.example           # copy → .env.prod, fill secrets
├── postgres/init-multiple-dbs.sh
├── k8s/                         # kustomize-based manifests (namespace, deploys, svc, HPA, ingress)
└── helm/explorenext/           # optional Helm chart (same topology, values-driven)
```

## 1. Build the service jars

The service `Dockerfile`s copy a pre-built fat jar from `target/`. Build first:

```bash
for s in auth-service place-service trip-service booking-service social-service; do
  (cd "$s" && mvn -B clean package -DskipTests)
done
```

## 2. Docker Compose (single host / staging)

```bash
cd deploy
cp .env.prod.example .env.prod   # set JWT_SECRET, INTERNAL_SERVICE_KEY, DB creds, CORS origins…
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

- API ports: 8080–8084. Prometheus: 9090. Grafana: 3001.
- Health: `curl localhost:8080/actuator/health/readiness` (per service).
- One Postgres holds all 5 databases (created by `postgres/init-multiple-dbs.sh`).

## 3. Kubernetes (kustomize)

```bash
# 1. create the real secret (never commit it)
kubectl create namespace explorenext
kubectl -n explorenext create secret generic explorenext-secrets \
  --from-literal=JWT_SECRET="$JWT_SECRET" \
  --from-literal=INTERNAL_SERVICE_KEY="$INTERNAL_SERVICE_KEY" \
  --from-literal=DB_USERNAME="$DB_USERNAME" \
  --from-literal=DB_PASSWORD="$DB_PASSWORD"

# 2. apply everything (edit image refs / ingress host first)
kubectl apply -k deploy/k8s
```

Managed Postgres/Redis/Mongo (RDS / ElastiCache / Atlas) are assumed; point
`DB_HOST`, `REDIS_HOST`, `MONGODB_URI` in the ConfigMap at them.

## 4. Helm (optional)

```bash
helm upgrade --install explorenext deploy/helm/explorenext \
  --namespace explorenext --create-namespace \
  --set image.owner=<ghcr-owner> --set image.tag=v1.0.0
```

## 5. Blue/green readiness

- All Deployments use `RollingUpdate` with `maxUnavailable: 0` — no capacity loss during rollout.
- Readiness probes gate traffic on `/actuator/health/readiness`; a pod only receives traffic once DB/Redis are reachable.
- Flyway migrations are **backward-compatible** (additive: new indexes/tables). For blue/green, always ship expand-then-contract migrations so the old version keeps working against the new schema.
- Rollback: `kubectl rollout undo deployment/<svc>` (or `helm rollback`). DB rollback is documented in `docs/database.md`.
