# Lab 8 — Scoring de créditos con tablas de decisión

**Módulo:** 8 · **Duración estimada:** 3-4 h · **Código Java:** sí (poco — el foco es DMN)

## Objetivo

Modelar la decisión de aprobación de créditos en DMN, integrarla al proceso con una business rule task y exponer la misma decisión por REST para simulaciones, sin duplicar la regla.

## Escenario

Solicitud de crédito de consumo:

```
inicio → [Calcular capacidad ⚙ creditos.capacidad] → [▦ Decidir crédito (DMN)] → <XOR según resultado>
   ├─ "APROBADO"          → [Desembolsar ⚙ creditos.desembolsar] → fin: Aprobado
   ├─ "REVISION_MANUAL"   → [Revisar 👤 analista] → <XOR> → (aprobar/rechazar)
   └─ "RECHAZADO"         → [Notificar ⚙ creditos.notificar-rechazo] → fin: Rechazado
```

Reglas de negocio (las modelarás tú):

| Regla | score | capacidadPago | Resultado | tasa |
|---|---|---|---|---|
| 1 | >= 750 | >= 0.3 | APROBADO | 0.14 |
| 2 | >= 750 | < 0.3 | REVISION_MANUAL | 0.16 |
| 3 | [600..750) | >= 0.4 | APROBADO | 0.19 |
| 4 | [600..750) | < 0.4 | REVISION_MANUAL | 0.21 |
| 5 | < 600 | - | RECHAZADO | null |

`capacidadPago` = (ingresos − gastos) / cuotaEstimada... la calcula el worker `creditos.capacidad` (ya implementado en el starter): la **preparación de datos es Java, la decisión es DMN**.

## Parte A — Modelar la tabla DMN

1. Desktop Modeler → *Create new DMN diagram*.
2. Crea una decisión "Decidir crédito" con **Decision ID** `decision-credito`, tipo *Decision table*, **hit policy Unique**.
3. Inputs: `score` (number), `capacidadPago` (number). Outputs: `resultado` (string), `tasa` (number).
4. Traduce las 5 reglas de la tabla. Cuidado con los límites: usa `[600..750)` y `>= 750` para que 750 caiga en una sola fila.
5. Guarda como `decision-credito.dmn` en `starter/src/main/resources/dmn/`.

Prueba desde el Modeler sin desplegar: botón "play" (*DMN testing*): evalúa `score=750, capacidadPago=0.3` → debe dar APROBADO/0.14 y ninguna otra fila.

✅ **Checkpoint A:** casos límite verificados a mano: (599, 0.9) → RECHAZADO · (600, 0.4) → APROBADO · (600, 0.39) → REVISION_MANUAL · (750, 0.29) → REVISION_MANUAL.

## Parte B — Integrar al proceso

El BPMN del starter ya tiene la business rule task configurada con Decision ID `decision-credito` y result variable `decision`. Los gateways usan `= decision.resultado = "APROBADO"`, etc.

1. Verifica en `App.java` que el `@Deployment` incluye `**/*.dmn` además de `**/*.bpmn`.
2. Arranca la app y ejecuta:

```bash
curl -X POST http://localhost:8080/v2/process-instances \
  -H "Content-Type: application/json" \
  -d '{"processDefinitionId": "solicitud-credito", "variables": {"solicitudId": "CR-01", "score": 780, "ingresos": 6000000, "gastos": 2000000, "montoSolicitado": 20000000, "plazoMeses": 48}}'
```

✅ **Checkpoint B:** CR-01 termina en `Aprobado`; en Operate, la variable `decision` es un objeto `{resultado: "APROBADO", tasa: 0.14}`. Ejecuta también un caso REVISION_MANUAL (completa la user task en Tasklist) y un RECHAZADO.

## Parte C — Ver la decisión en Operate

En Operate, dentro de la instancia, haz clic en la business rule task → enlace a la **evaluación de la decisión**: verás qué regla disparó y con qué inputs. Esta trazabilidad ("¿por qué se rechazó a este cliente?") es oro para auditoría/regulación.

✅ **Checkpoint C:** identifica en Operate la fila exacta que disparó para tu caso RECHAZADO.

## Parte D — La misma decisión por REST (sin proceso)

Completa el TODO en `SimulacionController`: usa `camunda.newEvaluateDecisionCommand().decisionId("decision-credito").variables(...)` para exponer `POST /simulaciones` que responde el resultado sin crear instancias. Así la web de "simula tu crédito" usa **la misma regla desplegada** — cero duplicación.

```bash
curl -X POST http://localhost:9400/simulaciones \
  -H "Content-Type: application/json" \
  -d '{"score": 640, "ingresos": 4000000, "gastos": 1500000, "montoSolicitado": 10000000, "plazoMeses": 36}'
```

✅ **Checkpoint D:** la simulación devuelve el mismo resultado que tendría el proceso.

## Parte E — Cambio de regla en caliente

Negocio pide: "score >= 720 con capacidad >= 0.35 también se aprueba". Agrega la fila a la tabla (cuidando que Unique no se rompa: ajusta la fila 2 a `[720..750)`... piensa bien los rangos), **despliega solo el DMN** desde el Modeler y ejecuta un caso (735, 0.36).

✅ **Checkpoint E:** el caso se aprueba **sin reiniciar la aplicación Java ni tocar el BPMN**. Ese es el argumento de venta de DMN: reglas con ciclo de vida propio.

## Para reflexionar

1. ¿Qué fila catch-all falta para que un `score = null` no genere incident? ¿Deberías agregarla o preferir el incident?
2. ¿Qué pasaría si la tasa dependiera de 6 factores más? ¿Una tabla de 200 filas o un DRD con decisiones intermedias?

## Archivos

- [`starter/`](starter/) — proceso + workers listos, DMN por crear, TODO en simulaciones
- [`solucion/`](solucion/) — incluye `decision-credito.dmn` terminado (con la fila de la Parte E comentada en nota)

→ Siguiente: [Módulo 9 — Testing de procesos](../../guias/modulo-09-testing-procesos.md)
