# Lab 11 — Dashboard Grafana y tuning de workers bajo carga

**Módulo:** 11 · **Duración estimada:** 4-5 h · **Código Java:** sí (worker de carga + Micrometer)

## Objetivo

Montar la observabilidad de las tres capas (motor, worker, negocio), generar carga real, ver el cuello de botella en un dashboard y eliminarlo con tuning — midiendo antes y después.

## Arquitectura del lab

```
[generador de carga] → clúster (Lab 10 o c8run) ← [worker-lento (el sistema bajo prueba)]
        Prometheus ──scrape──> Zeebe :9600/actuator/prometheus
        Prometheus ──scrape──> worker :9500/actuator/prometheus
        Grafana ──> Prometheus
```

El starter incluye:

- `docker-compose-monitoring.yml` — Prometheus + Grafana preconfigurados (scrapea `host.docker.internal:9600` y `:9500`)
- `worker-lento/` — app Spring Boot con un worker `carga.trabajo` que simula 200 ms de I/O, con Actuator + Micrometer expuestos
- `generador/` — clase `GeneradorCarga` que crea N instancias/segundo del proceso `proceso-carga` (una sola service task)

## Parte A — Levantar la observabilidad

1. Clúster arriba (c8run sirve; verifica métricas: `curl http://localhost:9600/actuator/prometheus | head`).
2. `docker compose -f docker-compose-monitoring.yml up -d`
3. Grafana en http://localhost:3000 (admin/admin). El datasource Prometheus ya está provisionado; importa los dashboards oficiales de Zeebe (instrucciones en `starter/README-dashboards.md`) o crea paneles con las queries sugeridas abajo.
4. Arranca `worker-lento` y verifica su endpoint: `curl http://localhost:9500/actuator/prometheus | grep camunda`

✅ **Checkpoint A:** en Grafana ves métricas del broker y del worker (targets UP en http://localhost:9090/targets).

## Parte B — Línea base bajo carga

1. Configura el worker con la configuración "mala" a propósito (ya viene así): `max-jobs-active: 1`, `stream-enabled: false`.
2. Genera carga: `mvn -pl generador exec:java -Dexec.args="300 10"` (300 instancias, 10/s).
3. Observa en Grafana durante la corrida y anota:
   - Throughput de jobs completados/s
   - Jobs "esperando worker" (creados vs activados)
   - Tiempo total hasta drenar las 300 instancias (el generador lo imprime)

✅ **Checkpoint B:** tienes números de línea base escritos. Deberías ver ~5 jobs/s (1 job × 200 ms) y una cola creciente.

## Parte C — Tuning iterativo (el corazón del lab)

Aplica **un cambio a la vez**, repite la corrida y anota la mejora:

| Iteración | Cambio | Throughput esperado |
|---|---|---|
| 1 | `max-jobs-active: 32` | ~×30 (I/O-bound se paraleliza) |
| 2 | + `stream-enabled: true` | latencia de activación ~0; mejora p99 |
| 3 | + segunda réplica del worker (otro puerto) | ~×2 adicional |
| 4 | (experimento) variables de 100 KB por instancia en el generador | degradación visible: mide cuánta |

✅ **Checkpoint C:** tabla con 4 filas de resultados medidos. La lección no es la config final: es el **método** medir → cambiar → medir.

## Parte D — Métricas de negocio con Micrometer

Completa el TODO de `worker-lento`: un `Counter` (`negocio_trabajos_procesados_total`) y un `Timer` (`negocio_trabajo_duracion`) alrededor de la lógica del worker, con tag `resultado` (ok/error). Agrega un panel en Grafana con la p95 de tu timer.

✅ **Checkpoint D:** panel de negocio junto a los del motor: las tres capas de la guía en una pantalla.

## Parte E — Simular y detectar un incidente

1. Modifica temporalmente el worker: 10% de las ejecuciones lanza excepción.
2. Lanza carga y observa: incidents/min subiendo en las métricas del broker, tu counter con tag `resultado=error`, y los incidents en Operate.
3. ¿Cuál de las tres señales te habría despertado primero con una alerta bien puesta?

✅ **Checkpoint E:** puedes proponer las 3 alertas del módulo (autoevaluación #5) con queries concretas.

## Para reflexionar

1. ¿Qué panel le mostrarías al gerente de operaciones vs. al SRE vs. al dueño del proceso? (tres audiencias, tres dashboards)
2. Con tus números: ¿cuántas réplicas del worker necesitas para 1.000 pedidos/minuto con p95 < 2 s?

## Archivos

- [`starter/`](starter/) — compose de monitoreo + worker-lento + generador (TODO de Micrometer)
- [`solucion/`](solucion/) — con Micrometer implementado y configuración final comentada

→ Siguiente: [Módulo 12 — Proyecto final integrador](../../guias/modulo-12-proyecto-final.md)
