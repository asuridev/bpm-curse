# Módulo 10 — Despliegue Self-Managed y operación

## Objetivos de aprendizaje

1. Entender los componentes del stack Self-Managed de producción y sus dependencias.
2. Levantar y operar el stack con **Docker Compose**; conocer el camino a Kubernetes/Helm.
3. Configurar autenticación (Identity/OIDC) y conectar clientes con credenciales.
4. Usar **Connectors** out-of-the-box (REST) y entender su modelo.
5. Conocer backups, actualizaciones y el día 2 de operación.

## 1. Del c8run al stack de producción

c8run te dio todo en un proceso local sin auth — perfecto para desarrollar, insuficiente para producción. El stack completo:

```mermaid
flowchart TB
  subgraph OC[Orchestration Cluster - imagen camunda/camunda]
    Z[Zeebe broker + gateway]
    OP[Operate]
    TL[Tasklist]
    ID[Identity]
    API[API REST v2 / gRPC]
  end
  ES[(Elasticsearch<br/>almacenamiento secundario:<br/>histórico consultable)]
  CN[Connectors runtime]
  KC[Proveedor OIDC<br/>Keycloak / Entra ID / etc.]
  APP[Tus microservicios<br/>workers + client]
  OC --> ES
  CN --> OC
  ID --- KC
  APP -- credenciales OAuth --> OC
```

Puntos clave:

- Desde 8.8, Zeebe/Operate/Tasklist/Identity corren en **una sola imagen** (`camunda/camunda`) como Orchestration Cluster: menos piezas que versiones previas.
- **Elasticsearch** (u OpenSearch) es el almacenamiento secundario: lo que ves en Operate/Tasklist (histórico, búsquedas) vive ahí. Zeebe en sí solo necesita disco local para su log.
- **Connectors** es un runtime aparte que ejecuta las integraciones predefinidas.
- **Identity + OIDC**: la gestión de usuarios/clients. Puede usar el Identity embebido o federarse a tu Keycloak/Entra ID corporativo.

### ¿Docker Compose o Kubernetes?

- **Docker Compose**: entornos de desarrollo/QA compartidos, demos, pruebas de configuración. Lo que usarás en el lab.
- **Kubernetes + Helm chart oficial** (`camunda/camunda-platform`): producción real — réplicas de brokers, rolling updates, autoscaling de connectors. Los conceptos que aprendas en Compose (variables de entorno, dependencias, volúmenes) se trasladan 1:1 a los values del chart.

## 2. Conceptos de clúster Zeebe que debes conocer

| Concepto | Qué es | Por qué te importa |
|---|---|---|
| **Broker** | Nodo que almacena y procesa | Réplicas = tolerancia a fallos |
| **Partición** | Shard del log de eventos; cada instancia de proceso vive en una | Paralelismo horizontal (más particiones = más throughput) |
| **Replication factor** | Copias de cada partición (Raft) | 3 en producción: aguanta la caída de 1 broker |
| **Gateway** | Punto de entrada gRPC/REST | Lo que tus clientes ven; puede escalar aparte |
| **Exporter** | Stream de eventos hacia fuera (Elasticsearch) | Así se llenan Operate y tus data lakes |

Regla de dimensionamiento inicial: particiones = brokers (p. ej. 3/3, RF 3) y ajusta con datos reales (módulo 11).

## 3. Seguridad: de "demo/demo" a OAuth

Con Identity habilitado, cada aplicación cliente necesita un **client** M2M (machine-to-machine):

```yaml
camunda:
  client:
    mode: self-managed
    grpc-address: http://camunda.midominio:26500
    rest-address: http://camunda.midominio:8080
    auth:
      client-id: ms-pagos
      client-secret: ${CAMUNDA_CLIENT_SECRET}     # nunca en el yaml
      token-url: http://keycloak.midominio/realms/camunda/protocol/openid-connect/token
```

Buenas prácticas mínimas: un client por microservicio (revocable individualmente), secretos por variable de entorno/vault, TLS en gateway y UIs, y usuarios humanos federados desde tu directorio (no cuentas locales).

## 4. Connectors: integraciones sin escribir workers

Un **Connector** es un worker genérico preconstruido + una plantilla en el Modeler. El REST Connector, por ejemplo: en lugar de escribir un worker que llame una API, configuras en la service task URL, método, headers, body (con FEEL) y mapeo del response a variables.

- **Outbound** (proceso → mundo): REST, Kafka producer, SendGrid, Slack, bases de datos...
- **Inbound** (mundo → proceso): webhook que inicia procesos, Kafka consumer que correlaciona mensajes.
- Los **secrets** de los connectors (API keys) se configuran en el runtime de connectors, no en el BPMN.

¿Connector o worker propio? Connector para integraciones estándar simples (llamar una API, publicar a Kafka). Worker propio cuando hay lógica de negocio, transformaciones complejas o quieres testear/versionar en tu repo. No caigas en "todo connectors": un BPMN lleno de config HTTP es tan ilegible como un worker god-service.

## 5. Día 2: operación

- **Backups**: coordinados entre el estado de Zeebe y los índices de Elasticsearch (API de backup del clúster). Prográmalos y **prueba el restore**.
- **Actualizaciones**: sigue las guías de upgrade versión a versión (8.7 → 8.8 → ...); en K8s son rolling updates. Nunca saltes versiones mayores sin leer el manual de migración.
- **Retención**: el histórico en Elasticsearch crece sin límite si no configuras ILM/retención — define cuánto histórico necesita negocio/auditoría.
- **Monitoreo**: Zeebe expone métricas Prometheus (módulo 11); alerta sobre brokers unhealthy, backpressure y crecimiento de incidents.

## Autoevaluación

1. ¿Qué componente almacena lo que ves en Operate y qué pasa (y qué NO pasa) si se cae?
2. Con 3 brokers y replication factor 3, ¿cuántos brokers pueden caer sin perder disponibilidad de una partición?
3. ¿Por qué un client OAuth por microservicio y no uno compartido?
4. ¿REST Connector o worker propio para: (a) notificar a Slack, (b) calcular la tarifa con reglas del negocio + 2 APIs internas?
5. ¿Qué dos cosas deben respaldarse coordinadamente?

## Siguiente paso

→ [Lab 10: Stack completo con Docker Compose, Identity y Connectors](../labs/lab-10-self-managed/LAB.md)
