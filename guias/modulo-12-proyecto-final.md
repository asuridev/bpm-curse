# Módulo 12 — Proyecto final integrador: Onboarding bancario (KYC)

## Objetivo del módulo

Ya no hay teoría nueva: este módulo integra **todo** el programa en un caso real de complejidad profesional. Trabajarás como lo harías en un proyecto de verdad: partiendo de requisitos de negocio, diseñando el proceso y los contratos, implementando microservicios, y entregando con tests y observabilidad.

La guía del proyecto, los requisitos completos, los hitos y la rúbrica están en el lab:

→ [Lab 12: Onboarding bancario (KYC) end-to-end](../labs/lab-12-proyecto-kyc/LAB.md)

## Qué integra de cada módulo

| Módulo | Se aplica en |
|---|---|
| 1-2 | Modelado del proceso principal legible por negocio |
| 3 | Workers Spring Boot en cada microservicio |
| 4 | Inicio por API, correlación del resultado de verificación externa (webhook) |
| 5 | Errores de negocio (documento ilegible), retries (bureau caído), timeouts (cliente no responde) |
| 6 | 3 microservicios con contratos limpios |
| 7 | Call activity reutilizable, multi-instance (verificación por documento), saga de compensación |
| 8 | DMN de nivel de riesgo (matriz PEP/país/monto) |
| 9 | Suite CPT completa |
| 10 | Despliegue sobre el stack Self-Managed con auth |
| 11 | Dashboard y métricas del proceso |

## Cómo abordarlo (método recomendado)

1. **Lee los requisitos dos veces** antes de abrir el Modeler.
2. **Modela primero, en papel**, el proceso principal con eventos y errores. Valídalo contra cada requisito: ¿dónde se cumple?
3. **Define los contratos** (job types, variables, errores BPMN) en un `CONTRATOS.md` antes de escribir Java — como harías con un API-first design.
4. Implementa por **hitos verticales** (cada hito = algo demostrable end-to-end), no por capas.
5. Tests desde el hito 1, no al final.

## Después del proyecto: tu ruta de experto

- **Certificación**: Camunda ofrece certificaciones oficiales; con este programa cubres el temario técnico.
- **Comunidad**: foro (forum.camunda.io), Camunda Community Hub en GitHub.
- **Profundizaciones**: Optimize para inteligencia de procesos, RPA/IDP, arquitecturas multi-región, benchmarking serio de Zeebe.
- **El libro**: *Practical Process Automation* (Bernd Ruecker, O'Reilly) — consolida la filosofía detrás de todo lo que practicaste.
