# Cheatsheet de comandos frecuentes

## Camunda 8 Run

```powershell
.\c8run.exe start          # arrancar (UI en http://localhost:8080, demo/demo)
.\c8run.exe stop           # detener
```

## Docker Compose (stack completo, Lab 10)

```powershell
docker compose up -d       # levantar
docker compose ps          # estado
docker compose logs -f camunda   # logs de un servicio
docker compose stop        # parar conservando datos
docker compose down -v     # eliminar todo, incluidos volúmenes
```

## API REST del Orchestration Cluster (v2)

Base: `http://localhost:8080/v2` (en c8run sin auth; con Identity agrega `-H "Authorization: Bearer $TOKEN"`).

```bash
# desplegar recursos
curl -X POST http://localhost:8080/v2/deployments \
  -F "resources=@proceso.bpmn"

# crear instancia de proceso
curl -X POST http://localhost:8080/v2/process-instances \
  -H "Content-Type: application/json" \
  -d '{"processDefinitionId": "proceso-pedido", "variables": {"pedidoId": "P-001"}}'

# publicar mensaje (correlación)
curl -X POST http://localhost:8080/v2/messages/correlation \
  -H "Content-Type: application/json" \
  -d '{"name": "pago-confirmado", "correlationKey": "P-001", "variables": {"ok": true}}'

# buscar user tasks
curl -X POST http://localhost:8080/v2/user-tasks/search \
  -H "Content-Type: application/json" -d '{}'

# completar una user task
curl -X POST http://localhost:8080/v2/user-tasks/{userTaskKey}/completion \
  -H "Content-Type: application/json" \
  -d '{"variables": {"aprobado": true}}'

# topología del clúster
curl http://localhost:8080/v2/topology
```

## Maven (labs)

```powershell
mvn spring-boot:run                        # ejecutar el servicio
mvn -q compile                             # compilar rápido
mvn test                                   # tests (módulo 9 usa Camunda Process Test + Docker)
```

## Diagnóstico rápido

| Síntoma | Revisa |
|---|---|
| Worker no toma jobs | ¿`type` del BPMN == `type` del `@JobWorker`? ¿gRPC 26500 accesible? |
| Instancia "congelada" | Operate → pestaña Incidents de la instancia |
| Mensaje no correlaciona | `correlationKey` publicado vs. valor de la variable en la suscripción; TTL del mensaje |
| Gateway falla | Falta default flow o la condición FEEL evalúa a null |
