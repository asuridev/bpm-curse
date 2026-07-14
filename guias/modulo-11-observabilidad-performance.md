# Módulo 11 — Observabilidad, performance y escalado

## Objetivos de aprendizaje

1. Instrumentar el clúster y los workers con **Prometheus + Grafana** (y Micrometer en Spring).
2. Diagnosticar cuellos de botella: ¿el broker, el worker o el servicio de atrás?
3. Tunear workers: `maxJobsActive`, hilos, **job streaming**, timeouts.
4. Dimensionar particiones y entender el **backpressure** de Zeebe.
5. Versionar y **migrar instancias** de proceso en caliente.

## 1. Las tres capas de observabilidad

| Capa | Qué mides | Herramienta |
|---|---|---|
| **Negocio** | ¿Cuántas compras? ¿Dónde se atascan? ¿Cuánto tarda una aprobación? | Operate (individual), Optimize/exportes a tu BI (agregado) |
| **Motor** | Throughput por partición, latencia de procesamiento, backpressure, incidents | Métricas Prometheus de Zeebe (`:9600/actuator/prometheus`) + dashboards Grafana oficiales |
| **Workers** | Jobs activados/completados/fallidos, duración por type, saturación del pool | Micrometer en tu Spring Boot (`/actuator/prometheus`) |

Los tres niveles responden preguntas distintas. "Los pedidos tardan" puede ser: una user task sin gente (negocio), una partición saturada (motor) o un worker con `maxJobsActive` bajo (worker). Sin las tres capas, adivinas.

### Métricas del motor que debes alertar

- `zeebe_backpressure_requests_total` / tasa de rechazos: el broker está defendiéndose (ver §4).
- Latencia de exporters: si el exporter a Elasticsearch se atrasa, Operate "miente" (muestra el pasado).
- Incidents creados por minuto: subida = algo se rompió aguas abajo.
- Salud de particiones/roles Raft: cambios de líder frecuentes = problemas de red/disco.

## 2. Diagnóstico de cuellos de botella (el árbol de decisión)

```mermaid
flowchart TD
  A[Proceso lento] --> B{¿Dónde pasa el tiempo?<br/>Operate: duración por elemento}
  B -- en una service task --> C{¿Jobs esperando activación?}
  C -- sí --> D[Worker saturado:<br/>sube maxJobsActive / réplicas / streaming]
  C -- no, activados pero lentos --> E[El servicio de atrás es lento:<br/>optimiza el servicio, no Camunda]
  B -- en user tasks --> F[Problema de personas/asignación:<br/>rebalancea grupos, SLAs, recordatorios]
  B -- repartido en todo --> G{¿Backpressure alto?}
  G -- sí --> H[Motor al límite:<br/>más particiones/brokers, revisa disco]
  G -- no --> I[Revisa red/exporters/payload de variables]
```

## 3. Tuning de workers (el 80% de los casos)

```yaml
camunda:
  client:
    worker:
      defaults:
        max-jobs-active: 32     # cuántos jobs simultáneos acepta cada worker
        stream-enabled: true    # push en vez de polling: menos latencia
```

- **`maxJobsActive`**: el "pool" de trabajo simultáneo. Súbelo si tu worker es I/O-bound (llamadas HTTP) y el pool de hilos lo aguanta; con 32 jobs y ~100 ms por job, un solo pod procesa ~320 jobs/s.
- **Job streaming** (`stream-enabled`): en lugar de preguntar cada X segundos, el gateway te empuja jobs apenas existen. Baja la latencia por task de ~decenas/cientos de ms a casi cero. Actívalo salvo razones específicas.
- **`timeout` (lock)**: > p99 real del trabajo. Muy corto = jobs duplicados; muy largo = recuperación lenta tras caídas.
- **Réplicas**: el escalado horizontal de siempre; Zeebe reparte jobs entre todas las instancias suscritas. Sin locks distribuidos, sin coordinación tuya.
- **Anota por type**: `@JobWorker(type = "x", maxJobsActive = 64, timeout = 30_000L)` para overrides puntuales.

Y la optimización que nadie mira: **variables pequeñas**. Cada job viaja con variables; un JSON de 200 KB en la instancia multiplica I/O en todo el pipeline. Usa `fetchVariables` en el worker para traer solo lo necesario.

## 4. Backpressure y particiones

Zeebe protege su latencia rechazando requests cuando una partición se satura (respuesta `RESOURCE_EXHAUSTED`). El client del SDK reintenta automáticamente, pero si ves backpressure sostenido:

1. ¿Disco lento? (Zeebe es intensivo en I/O de disco; NVMe en producción)
2. ¿Pocas particiones? Se fijan **al crear el clúster** (cambiarlas = migración): dimensiona con margen.
3. ¿Payloads gigantes o bucles calientes en el modelo? (multi-instance de miles, ciclos sin espera)

Orden de magnitud para calibrar expectativas: un clúster modesto (3 brokers, 3 particiones) procesa cientos de tasks/segundo sostenidos; los benchmarks oficiales llegan mucho más arriba. Tu problema casi nunca será Zeebe: serán tus workers y servicios.

## 5. Versionado y migración de instancias

Desplegar un BPMN modificado crea la versión N+1. ¿Y las instancias vivas en N?

- **Estrategia por defecto**: dejarlas terminar en N ("run to completion"). Válida para procesos cortos.
- **Migración de instancias**: para procesos largos (días/meses), Operate (y la API `migrate`) permite mover instancias de N a N+1 mapeando elementos (`Task_A` → `Task_A`). Funciona cuando la estructura es compatible; planea los cambios para que lo sea (agregar tareas es fácil; borrar la tarea donde hay 1.000 tokens no).
- **Regla de oro**: nunca "arreglas" un proceso borrando y redesplegando con el mismo ID a la ligera — las instancias vivas no desaparecen; gestiónalas (migrar, cancelar o dejar terminar).

## Autoevaluación

1. Los pedidos tardan 4 h en "Cobrar" pero `ms-pagos` responde en 80 ms. Recorre el árbol de diagnóstico: ¿cuáles son las 2 causas más probables y cómo las confirmas con métricas?
2. ¿Qué cambia exactamente job streaming vs. polling y en qué métrica lo verías?
3. ¿Por qué las particiones se deciden "con margen" al inicio?
4. Tienes 10.000 instancias vivas de un proceso de 60 días y necesitas agregar una tarea de auditoría. Plan completo.
5. ¿Qué alerta configurarías primero si solo pudieras tener tres?

## Siguiente paso

→ [Lab 11: Dashboard Grafana y tuning de workers bajo carga](../labs/lab-11-observabilidad/LAB.md)
