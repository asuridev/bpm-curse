# Lab 10 — Stack completo con Docker Compose, Identity y Connectors

**Módulo:** 10 · **Duración estimada:** 3-5 h · **Código Java:** reconfiguración (auth)

## Objetivo

Pasar del c8run de desarrollo al stack Self-Managed completo: levantarlo con Docker Compose, entender cada servicio, asegurar la conexión de un microservicio con OAuth y usar el REST Connector sin escribir un worker.

## Requisitos

- Docker Desktop con ≥ 8 GB de RAM asignada
- **Detén c8run** antes de empezar (`.\c8run.exe stop`) — los puertos chocan

## Parte A — Levantar el stack oficial

```powershell
git clone https://github.com/camunda/camunda-distributions.git
cd camunda-distributions/docker-compose/versions/camunda-8.8
docker compose up -d
docker compose ps
```

Mientras arranca (2-5 min), abre el `docker-compose.yaml` y responde en tu cuaderno:

1. ¿Qué servicios define? (orchestration cluster, elasticsearch, connectors, ...)
2. ¿Qué variables de entorno recibe el servicio principal de Camunda? Identifica las de Elasticsearch y las de seguridad de la API.
3. ¿Qué volúmenes persisten datos? ¿Qué pasa con `docker compose down -v`?

✅ **Checkpoint A:** http://localhost:8080 responde; entra con `demo`/`demo`. `curl http://localhost:8080/v2/topology` (con las credenciales que exija la configuración) muestra el broker healthy.

## Parte B — Radiografía del stack

1. `docker compose logs -f camunda` (o el nombre del servicio principal): identifica en el log el arranque de Zeebe, el exporter a Elasticsearch y el arranque de las webapps.
2. Consulta Elasticsearch directamente y mira los índices que Camunda creó:

```bash
curl http://localhost:9200/_cat/indices?v
```

3. Apaga **solo** Elasticsearch (`docker compose stop elasticsearch`), despliega el proceso del Lab 3 desde el Modeler y ejecútalo. ¿Funciona el motor? ¿Qué deja de funcionar (Operate)? Vuelve a encenderlo y observa cómo el histórico "se pone al día".

✅ **Checkpoint B:** puedes explicar la separación motor (Zeebe) vs. almacenamiento secundario (Elasticsearch) habiéndola visto fallar.

## Parte C — Conectar tu microservicio con autenticación

El compose de 8.8 trae la API protegida (auth básica/OIDC según configuración). Configura el proyecto del **Lab 3** para conectarse a este clúster:

1. En Identity (UI) crea una **aplicación/client M2M** `lab03-registro` y copia el client-id/secret.
2. En `application.yaml` del Lab 3 agrega el bloque `camunda.client.auth.*` (guía del módulo, sección 3) con el secret en variable de entorno:

```powershell
$env:CAMUNDA_CLIENT_SECRET = "<el-secret>"
mvn spring-boot:run
```

3. Ejecuta una instancia y verifica el flujo completo.

> Si el compose de tu versión usa solo auth básica para la API, el ejercicio equivalente es configurar `camunda.client.auth.username/password`. Lee la documentación del compose que clonaste — parte del objetivo del lab es aprender a leer la configuración real de tu versión.

✅ **Checkpoint C:** el Lab 3 corre contra el stack asegurado; sin el secret, la conexión falla con 401 (pruébalo).

## Parte D — REST Connector (integración sin worker)

Modela un mini-proceso `consulta-clima`:

1. Start → **service task con REST Connector** (en el Modeler: cambia el template de la task a *REST Outbound Connector*) → script task que arma un mensaje → end.
2. Configura el connector: método GET, URL `https://api.open-meteo.com/v1/forecast?latitude=4.71&longitude=-74.07&current_weather=true` (API pública sin key), y en *Result expression*: `= { temperatura: response.body.current_weather.temperature }`.
3. Despliega y ejecuta. El **runtime de connectors** del compose ejecuta la llamada — tú no escribiste ni una línea de Java.

✅ **Checkpoint D:** la variable `temperatura` aparece en Operate con el valor real de la API.

## Parte E — Simulacro de operación

1. **Caída de un servicio:** `docker compose stop connectors` → ejecuta `consulta-clima` → el job espera. Enciende y verifica que continúa.
2. **Parada y arranque completos:** `docker compose stop` / `docker compose start` → confirma que las instancias e histórico sobreviven.
3. **Zona de peligro:** lee (no ejecutes) qué haría `docker compose down -v`. ¿Qué perderías exactamente?

✅ **Checkpoint E:** sabes detener/arrancar/perder el stack y explicar cada caso.

## Para reflexionar

1. Mapea cada servicio del compose a lo que sería en Kubernetes con el Helm chart (busca `camunda-platform` en Artifact Hub y compara values).
2. ¿Qué le falta a este compose para ser producción? (TLS, réplicas, backups, retención, OIDC corporativo...) Haz tu checklist.

→ Siguiente: [Módulo 11 — Observabilidad, performance y escalado](../../guias/modulo-11-observabilidad-performance.md)
