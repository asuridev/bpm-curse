# Módulo 1 — Fundamentos de BPM y arquitectura de Camunda 8

## Objetivos de aprendizaje

Al terminar este módulo podrás:

1. Explicar qué es BPM y qué problema resuelve la **orquestación de procesos** en una arquitectura de microservicios.
2. Distinguir **orquestación** de **coreografía** y decidir cuándo conviene cada una.
3. Describir la arquitectura de Camunda 8: Zeebe, Operate, Tasklist, Connectors, Modeler.
4. Entender por qué Camunda 8 es fundamentalmente distinto de Camunda 7 (y de un motor embebido).

## 1. ¿Qué es BPM y por qué te importa como desarrollador backend?

**BPM (Business Process Management)** es la disciplina de modelar, ejecutar, monitorear y mejorar procesos de negocio. Un *proceso* es una secuencia de pasos —automáticos y humanos— que persigue un objetivo: aprobar un crédito, despachar un pedido, dar de alta un cliente.

Como desarrollador Spring Boot seguramente ya has implementado procesos... sin saberlo:

- Un `@Service` que llama a inventario, luego a pagos, luego a envíos, con `try/catch` para deshacer si algo falla.
- Una tabla `orders` con una columna `status` que va mutando (`CREATED → PAID → SHIPPED`) y jobs programados que la revisan.
- Colas Kafka/RabbitMQ donde cada servicio reacciona a eventos del anterior.

Todo eso **es** lógica de proceso, pero está dispersa en código, columnas de estado y colas. Los problemas aparecen rápido:

- **¿En qué estado está el pedido 4711?** → consultas SQL artesanales.
- **¿Dónde se atascan los pedidos?** → nadie sabe sin agregarlo a mano.
- **Cambió el negocio** ("ahora pedidos > $1000 requieren aprobación manual") → tocar 3 servicios.
- **Fallo a mitad de camino** → estado inconsistente, compensaciones ad-hoc.

Un **motor de orquestación de procesos** como Camunda extrae esa lógica a un modelo ejecutable (BPMN) y se encarga de: persistir el estado de cada instancia, reintentar, esperar días si hace falta, escalar, y darte visibilidad operativa de serie.

> **Idea clave:** el diagrama BPMN no es documentación. Es **código ejecutable** que además entiende negocio.

## 2. Orquestación vs. coreografía

```mermaid
flowchart LR
  subgraph Coreografía
    A[Pedidos] -- evento --> B[Pagos]
    B -- evento --> C[Envíos]
    C -- evento --> A
  end
  subgraph Orquestación
    O((Orquestador<br/>Camunda)) --> P[Pedidos]
    O --> Q[Pagos]
    O --> R[Envíos]
  end
```

| | Coreografía (eventos puros) | Orquestación (Camunda) |
|---|---|---|
| Acoplamiento | Bajo entre servicios, **alto al flujo implícito** | Servicios desacoplados; el flujo vive en un lugar |
| Visibilidad del proceso | Emergente, difícil de rastrear | Total: Operate muestra cada instancia |
| Cambiar el flujo | Tocar varios servicios | Cambiar el modelo BPMN |
| Timeouts, reintentos, compensación | Cada servicio los implementa | El motor los da de serie |
| Cuándo usarla | Integraciones simples, fan-out de notificaciones | Procesos de negocio end-to-end con estado y plazos |

No son excluyentes: es común que Camunda orqueste y **dentro** los servicios se comuniquen por eventos. La regla práctica: si necesitas responder "¿dónde está la instancia X y por qué se detuvo?", quieres orquestación.

## 3. Arquitectura de Camunda 8

```mermaid
flowchart TB
  M[Desktop / Web Modeler<br/>diseño BPMN y DMN] -->|deploy| Z
  subgraph OC[Orchestration Cluster]
    Z[Zeebe<br/>motor de workflow distribuido]
    OP[Operate<br/>monitoreo y resolución de incidents]
    TL[Tasklist<br/>tareas humanas]
    API[API REST v2 / gRPC]
  end
  Z --- OP
  Z --- TL
  CN[Connectors<br/>REST, Kafka, email...] --- Z
  W1[Tu microservicio Spring Boot<br/>job workers] -- gRPC/REST --> Z
  W2[Otro microservicio] -- gRPC/REST --> Z
```

- **Zeebe**: el corazón. Motor de workflow **distribuido** diseñado para alto throughput. No usa base de datos relacional: es un log de eventos replicado (Raft) particionado horizontalmente. Ejecuta los modelos BPMN.
- **Operate**: UI para operar: ver instancias vivas e históricas, variables, e **incidents** (fallos que requieren intervención) con opción de reintentar o modificar.
- **Tasklist**: UI donde los humanos completan **user tasks** (aprobaciones, formularios).
- **Connectors**: integraciones listas (REST, Kafka, SendGrid, etc.) configurables desde el Modeler sin escribir workers.
- **Modeler** (Desktop o Web): donde diseñas BPMN/DMN y despliegas.
- **API REST v2 / gRPC**: cómo tus aplicaciones hablan con el clúster.

Desde la versión 8.8 estos componentes se distribuyen como un **Orchestration Cluster** unificado (una sola app, un solo login) — lo que instalarás con Camunda 8 Run en el Lab 1.

### El patrón fundamental: external workers

Este es el cambio mental más importante viniendo de Spring puro. Camunda 8 **nunca ejecuta tu código**. El flujo es:

1. El proceso llega a una *service task* con `type = "enviar-email"`.
2. Zeebe crea un **job** y lo deja disponible.
3. Tu microservicio Spring Boot tiene un **job worker** suscrito a `"enviar-email"`: hace *pull* del job, ejecuta TU código en TU JVM, y reporta `complete` o `fail`.

Consecuencias que te van a encantar como desarrollador de microservicios:

- Tu servicio no arrastra ningún motor embebido: es un Spring Boot normal con una dependencia cliente.
- Escalas workers horizontalmente como cualquier microservicio (más réplicas = más throughput).
- Si tu servicio está caído, los jobs esperan; al volver, los procesa. Resiliencia gratis.
- Polyglot: un worker puede ser Java, Node, Go, Python... el proceso no se entera.

## 4. Camunda 7 vs. Camunda 8 (te lo van a preguntar)

Si buscas en Google/Stack Overflow encontrarás mucho material de Camunda 7. Aprende a distinguirlos:

| | Camunda 7 (legado) | Camunda 8 |
|---|---|---|
| Motor | Embebido en tu app o standalone, sobre **base de datos relacional** | Zeebe, distribuido, event-sourced, sin BD relacional |
| Tu código | Delegates ejecutados **dentro** del motor (`JavaDelegate`) | **Job workers externos** (pull) |
| Escalabilidad | Limitada por la BD | Horizontal por particiones |
| Expresiones | JUEL / scripts | **FEEL** |
| APIs | REST propia, Java API interna | gRPC + REST v2 |
| Estado | Fin de vida anunciado (mantenimiento) | Desarrollo activo |

Si un tutorial menciona `@RabbitListener`-style `JavaDelegate`, `execution.setVariable(...)` o `camunda-bpm-spring-boot-starter` → es Camunda 7, no te sirve aquí.

## 5. Vocabulario esencial

| Término | Significado |
|---|---|
| **Process definition** | El modelo BPMN desplegado (con versión) |
| **Process instance** | Una ejecución concreta del modelo (el pedido 4711) |
| **Token** | El "cursor" que avanza por el diagrama en cada instancia |
| **Job** | Unidad de trabajo pendiente de una service task |
| **Job worker** | Tu código que ejecuta jobs de un `type` |
| **Variable** | Dato de la instancia (JSON), visible en Operate |
| **Incident** | Fallo que detuvo la instancia y requiere intervención humana |
| **Correlación** | Enrutar un mensaje externo a la instancia correcta |

## Autoevaluación

1. ¿Por qué una columna `status` + jobs programados es una forma frágil de implementar un proceso? Da tres limitaciones concretas.
2. Tu equipo conecta 5 microservicios con eventos Kafka y nadie puede decir dónde se pierden los pedidos. ¿Orquestación o coreografía? ¿Por qué?
3. Explica con tus palabras por qué "Camunda 8 nunca ejecuta tu código" y qué ventajas operativas tiene eso.
4. ¿Qué componente usarías para: (a) ver por qué se atascó la instancia 123, (b) aprobar una solicitud como humano, (c) diseñar el proceso?
5. Un colega te pasa un tutorial que usa `JavaDelegate`. ¿Qué le dices?

*Respuestas: revisa las secciones 1, 2, 3 y 4. Si dudaste en la 3, relee "El patrón fundamental" — es la base de todo el programa.*

## Siguiente paso

→ [Lab 1: Instalar Camunda 8 Run y ejecutar tu primer proceso](../labs/lab-01-entorno/LAB.md)
