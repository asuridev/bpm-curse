# Dashboards para el Lab 11

## Dashboard oficial de Zeebe

1. Grafana → Dashboards → Import.
2. Importa el JSON del dashboard oficial de Zeebe desde el repositorio de Camunda:
   https://github.com/camunda/camunda/tree/main/monitor/grafana (archivo `zeebe.json`).
3. Selecciona el datasource "Prometheus".

## Paneles mínimos si prefieres crearlos a mano

| Panel | Query PromQL (orientativa) |
|---|---|
| Jobs completados/s | `rate(zeebe_element_instance_events_total{action="completed", type="SERVICE_TASK"}[1m])` |
| Instancias creadas/s | `rate(zeebe_executed_instances_total[1m])` |
| Backpressure | `rate(zeebe_dropped_request_count_total[1m])` |
| Jobs del worker (SDK) | busca métricas `camunda_job_*` del target `worker-lento` |
| Tu métrica de negocio (Parte D) | `rate(negocio_trabajos_procesados_total[1m])` y `histogram_quantile(0.95, rate(negocio_trabajo_duracion_seconds_bucket[5m]))` |

> Los nombres exactos de las métricas pueden variar entre versiones: usa el explorador de Prometheus (http://localhost:9090) y autocompleta con los prefijos `zeebe_`, `camunda_` y `negocio_`. Aprender a descubrir métricas reales es parte del lab.
