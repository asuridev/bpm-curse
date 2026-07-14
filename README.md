# Programa de aprendizaje: de Spring Boot a experto en BPM con Camunda 8

Programa progresivo de **12 módulos** para desarrolladores backend Spring Boot que quieren dominar la orquestación de procesos con **Camunda 8** (versión 8.8, Self-Managed), integrar microservicios y resolver problemáticas reales.

## Cómo usar este programa

Cada módulo tiene dos piezas:

| Pieza | Ubicación | Contenido |
|---|---|---|
| **Guía pedagógica** | `guias/modulo-NN-*.md` | Teoría con analogías al mundo Spring, diagramas, preguntas de autoevaluación |
| **Laboratorio** | `labs/lab-NN-*/LAB.md` | Práctica paso a paso con checkpoints verificables, proyecto `starter/` (esqueleto) y `solucion/` |

**Metodología recomendada:** lee la guía → responde la autoevaluación → haz el laboratorio con el `starter/` → compara con `solucion/` solo al terminar (o al bloquearte más de 30 min). No avances de módulo sin completar los checkpoints del lab.

Ritmo sugerido: 1 módulo por semana (~4-6 h/semana) → programa completo en ~3 meses.

## Prerrequisitos

- **Java 21** (JDK) y **Maven 3.9+**
- **Docker Desktop** (para Camunda 8 Run y el stack completo)
- **Camunda Desktop Modeler** — descarga: https://camunda.com/download/modeler/
- Conocimientos que ya tienes: Spring Boot 3, REST, microservicios

Verifica tu entorno:

```bash
java -version    # 21+
mvn -version     # 3.9+
docker version   # Docker Desktop corriendo
```

## Ruta de aprendizaje

### Nivel 1 — Fundamentos
| # | Módulo | Lab |
|---|---|---|
| 1 | [Fundamentos de BPM y arquitectura Camunda 8](guias/modulo-01-fundamentos-bpm.md) | [Instalar Camunda 8 Run y ejecutar tu primer proceso](labs/lab-01-entorno/LAB.md) |
| 2 | [BPMN 2.0 esencial](guias/modulo-02-bpmn-esencial.md) | [Proceso de aprobación con gateways y user tasks](labs/lab-02-bpmn-aprobacion/LAB.md) |
| 3 | [Primer Job Worker con Spring Boot](guias/modulo-03-job-workers-spring.md) | [Registro de usuarios con service tasks](labs/lab-03-primer-worker/LAB.md) |

### Nivel 2 — Integración
| # | Módulo | Lab |
|---|---|---|
| 4 | [Comunicación con procesos: API y mensajes](guias/modulo-04-api-y-mensajes.md) | [Pedidos: iniciar procesos y correlacionar pagos](labs/lab-04-mensajes-pedidos/LAB.md) |
| 5 | [Manejo de errores y resiliencia](guias/modulo-05-errores-resiliencia.md) | [Pagos con fallos, reintentos y timeouts](labs/lab-05-errores-pagos/LAB.md) |
| 6 | [Orquestación de microservicios](guias/modulo-06-orquestacion-microservicios.md) | [E-commerce con 3 microservicios orquestados](labs/lab-06-ecommerce/LAB.md) |

### Nivel 3 — Avanzado
| # | Módulo | Lab |
|---|---|---|
| 7 | [Patrones avanzados de BPMN y Saga](guias/modulo-07-patrones-avanzados.md) | [Saga de reserva de viaje con compensaciones](labs/lab-07-saga-viajes/LAB.md) |
| 8 | [DMN y decisiones de negocio](guias/modulo-08-dmn-decisiones.md) | [Scoring de créditos con tablas de decisión](labs/lab-08-dmn-creditos/LAB.md) |
| 9 | [Testing de procesos](guias/modulo-09-testing-procesos.md) | [Suite de tests para el proceso de e-commerce](labs/lab-09-testing-ecommerce/LAB.md) |

### Nivel 4 — Experto / Producción
| # | Módulo | Lab |
|---|---|---|
| 10 | [Despliegue Self-Managed y operación](guias/modulo-10-self-managed.md) | [Stack completo con Docker Compose, Identity y Connectors](labs/lab-10-self-managed/LAB.md) |
| 11 | [Observabilidad, performance y escalado](guias/modulo-11-observabilidad-performance.md) | [Dashboard Grafana y tuning de workers bajo carga](labs/lab-11-observabilidad/LAB.md) |
| 12 | [Proyecto final integrador](guias/modulo-12-proyecto-final.md) | [Onboarding bancario (KYC) end-to-end](labs/lab-12-proyecto-kyc/LAB.md) |

## Recursos transversales

- [`recursos/docker/`](recursos/docker/) — Camunda 8 Run y Docker Compose por nivel
- [`recursos/cheatsheets/bpmn.md`](recursos/cheatsheets/bpmn.md) — símbolos BPMN y cuándo usarlos
- [`recursos/cheatsheets/feel.md`](recursos/cheatsheets/feel.md) — el lenguaje de expresiones FEEL
- [`recursos/cheatsheets/spring-sdk.md`](recursos/cheatsheets/spring-sdk.md) — propiedades `camunda.client.*` y anotaciones del SDK
- [`recursos/cheatsheets/comandos.md`](recursos/cheatsheets/comandos.md) — comandos frecuentes (c8run, docker, curl a la API)

## Documentación oficial (en inglés)

- Docs Camunda 8: https://docs.camunda.io
- SDK Spring: https://docs.camunda.io/docs/apis-tools/camunda-spring-boot-starter/getting-started/
- Foro: https://forum.camunda.io

## Convenciones de los laboratorios

- Java 21 + Spring Boot 3.x + Maven, dependencia `io.camunda:camunda-spring-boot-starter:8.8.x`
- Conexión por defecto a Camunda 8 Run local (`http://localhost:8080`, gRPC `26500`) sin autenticación
- Los archivos `.bpmn` y `.dmn` van en `src/main/resources/` y son editables con Desktop Modeler
