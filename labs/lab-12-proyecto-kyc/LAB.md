# Lab 12 — Proyecto final: Onboarding bancario (KYC)

**Módulo:** 12 · **Duración estimada:** 15-25 h (2-3 semanas a ritmo parcial) · **Modalidad:** proyecto guiado por hitos, **sin** pasos detallados

Este lab es distinto: recibes **requisitos de negocio** y una rúbrica, como en la vida real. La carpeta [`solucion-referencia/`](solucion-referencia/) contiene un diseño de referencia (proceso + contratos) para comparar **al final de cada hito** — no código completo: a esta altura, el código es lo que ya sabes hacer.

## El negocio

El banco "Naranja Digital" abre cuentas 100% en línea. Regulación exige verificación KYC (Know Your Customer) antes de activar la cuenta. Requisitos del negocio:

- **R1** — El cliente se registra vía app (API REST). Datos: nombre, documento de identidad, país, si es PEP (persona expuesta políticamente), monto de apertura y lista de documentos adjuntos (2-4 imágenes referenciadas por URL).
- **R2** — Cada documento adjunto se verifica **individualmente** contra un servicio de verificación documental (simulado). Un documento puede resultar: legible, ilegible (el cliente debe reenviarlo) o fraudulento.
- **R3** — Si algún documento es **fraudulento**, el onboarding se rechaza de inmediato y se reporta a cumplimiento.
- **R4** — Si hay documentos **ilegibles**, se solicita al cliente reenviarlos; tiene **48 h** o el onboarding expira.
- **R5** — Con documentos OK, se consulta el **bureau de crédito externo** (asíncrono: responde por webhook, puede tardar minutos y a veces se cae).
- **R6** — Con el resultado del bureau, una **matriz de riesgo** decide: riesgo BAJO → activación automática; MEDIO → revisión por un analista de cumplimiento (24 h de SLA con recordatorio); ALTO o PEP de país de alto riesgo → rechazo automático.
- **R7** — La activación crea: la cuenta (servicio de cuentas), la tarjeta (servicio de tarjetas) y envía la bienvenida. Si la creación de tarjeta falla definitivamente, se debe **deshacer** la cuenta creada y pasar a revisión manual.
- **R8** — El cliente puede **cancelar** su solicitud en cualquier momento antes de la activación.
- **R9** — Cumplimiento necesita saber: cuántos onboardings hay en cada etapa, tasa de rechazo por causa, y duración p95 del proceso.
- **R10** — La verificación documental (R2-R4) será reutilizada por otro proceso el año próximo (actualización anual de documentos).

## Arquitectura mínima exigida

- Camunda 8 Self-Managed (compose del Lab 10, con auth) — o c8run si tu máquina no aguanta, documentando la diferencia.
- Microservicios: `orquestador-onboarding` (API + BPMN), `ms-documentos`, `ms-bureau` (con endpoint webhook simulable por curl), `ms-cuentas` (cuentas + tarjetas).
- Un DMN para la matriz de riesgo (R6). Diseña tú las reglas: mínimo 3 factores (score del bureau, PEP, país) y 5 filas.
- Suite de tests CPT que cubra: camino feliz, fraude, expiración de 48 h, compensación de cuenta y la matriz DMN (casos límite).
- Métricas Prometheus del orquestador + un dashboard con lo que pide R9.

## Hitos

### Hito 1 — Diseño (sin código)
Entregables: BPMN del proceso principal + BPMN del subproceso de verificación documental (call activity, por R10) + `CONTRATOS.md` (job types, variables IN/OUT, errores BPMN, mensajes con sus correlation keys) + DMN en papel.

*Auto-chequeo:* recorre R1-R10 señalando dónde lo cumple tu diseño. R4 y R8 suelen revelar huecos: ¿qué elementos BPMN los resuelven? Compara recién entonces con `solucion-referencia/diseno.md`.

### Hito 2 — Esqueleto ejecutable
El proceso corre end-to-end con todos los workers "dummy" (logs). El multi-instance de documentos itera de verdad sobre la lista. Demo: crear un onboarding por curl y verlo completar en Operate.

### Hito 3 — Rutas de negocio completas
Fraude, ilegible + reenvío + expiración de 48 h, bureau por webhook con correlación, DMN integrada, revisión del analista en Tasklist con SLA y recordatorio. Demo: una instancia por cada ruta.

### Hito 4 — Resiliencia y saga
Bureau que falla transitoriamente (retries + backoff), compensación cuenta/tarjeta (R7), cancelación del cliente (R8, event subprocess). Demo: matar `ms-bureau` a mitad de proceso y verlo recuperarse.

### Hito 5 — Calidad y operación
Suite CPT verde en CI (o local), métricas + dashboard de R9, despliegue completo documentado en un README que un colega pueda seguir.

## Rúbrica de autoevaluación

| Criterio | Insuficiente | Competente | Experto |
|---|---|---|---|
| Modelado | El BPMN funciona pero solo tú lo entiendes | Negocio puede leerlo; errores de negocio modelados | Además: scopes, call activity y eventos elegidos con criterio justificable |
| Contratos | Variables ad-hoc | `CONTRATOS.md` completo y respetado | Además: mappings que aíslan proceso de servicios |
| Resiliencia | El camino feliz | Retries/timeouts/compensación implementados | Además: idempotencia demostrada (ejecuta dos veces y pruébalo) |
| Testing | Pruebas manuales | CPT de rutas principales | Además: contrato y DMN cubiertos; lo usaste para refactorizar |
| Operación | "Corre en mi máquina" | Compose + auth + README reproducible | Además: dashboard R9 y alertas propuestas |

**Estás listo para llamarte experto en formación avanzada** cuando cada fila esté al menos en "Competente" y puedas defender cada decisión de diseño frente a la referencia (no igualarla: defenderla).

## Reglas del juego

1. No mires `solucion-referencia/` antes de terminar cada hito.
2. Todo lo que simules (bureau, verificador documental), simúlalo con comportamiento controlable por datos de entrada (como el PSP del Lab 5).
3. Lleva un `DECISIONES.md`: cada vez que dudes entre dos diseños, escribe qué elegiste y por qué. Ese documento vale más que el código.

→ Al terminar: [Módulo 12 — cierre y ruta de experto](../../guias/modulo-12-proyecto-final.md)
