# Entornos locales de Camunda 8

Hay dos formas de levantar Camunda 8 en local según el nivel del programa:

## Opción A — Camunda 8 Run (módulos 1 a 9)

**Camunda 8 Run (c8run)** es la distribución ligera oficial para desarrollo: un solo comando levanta el Orchestration Cluster (Zeebe + Operate + Tasklist + API REST) y los Connectors.

1. Descarga la última versión 8.8 para Windows desde:
   https://github.com/camunda/camunda/releases (archivo `camunda8-run-8.8.x-windows-x86_64.zip`)
2. Descomprime, por ejemplo en `C:\camunda8-run\`
3. Arranca y detén con:

```powershell
cd C:\camunda8-run
.\c8run.exe start     # arrancar
.\c8run.exe stop      # detener
```

Endpoints una vez arriba:

| Componente | URL |
|---|---|
| Operate / Tasklist / Identity (UI unificada) | http://localhost:8080 (usuario `demo` / `demo`) |
| API REST del Orchestration Cluster | http://localhost:8080/v2/ |
| Zeebe gRPC | localhost:26500 |
| Connectors | http://localhost:8085 |

> Requiere Java 21+ en el PATH. Los datos se guardan localmente; `c8run.exe start` reanuda donde quedaste.

## Opción B — Docker Compose (módulos 10 en adelante)

Para el stack completo estilo producción (Elasticsearch, Connectors, gestión de usuarios, etc.) usa el `docker-compose.yaml` oficial:

```powershell
git clone https://github.com/camunda/camunda-distributions.git
cd camunda-distributions/docker-compose/versions/camunda-8.8
docker compose up -d
```

El Lab 10 explica cada servicio del compose y cómo configurarlo. Para detener sin perder datos: `docker compose stop`. Para borrar todo: `docker compose down -v`.

## ¿Cuál usar?

- **Aprendiendo BPMN y workers (módulos 1-9):** Camunda 8 Run. Menos RAM, arranque rápido, cero fricción.
- **Operación, seguridad, observabilidad (módulos 10-12):** Docker Compose completo.

Ambos exponen los mismos puertos por defecto (8080 / 26500), así que los proyectos de los labs funcionan igual contra cualquiera de los dos.
