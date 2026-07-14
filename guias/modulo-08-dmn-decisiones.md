# Módulo 8 — DMN y decisiones de negocio

## Objetivos de aprendizaje

1. Distinguir **lógica de decisión** (DMN) de **lógica de proceso** (BPMN) y de **lógica de servicio** (workers).
2. Crear **tablas de decisión** con entradas, salidas y **hit policies**.
3. Encadenar decisiones con **DRD** (Decision Requirements Diagram).
4. Invocar decisiones desde el proceso con **business rule tasks**.

## 1. ¿Por qué DMN? El problema del "if de negocio"

En cualquier dominio hay reglas que negocio cambia cada mes: límites de crédito, matrices de riesgo, tarifas, elegibilidad. Si viven en Java:

- Cada cambio = ticket + sprint + deploy.
- Negocio no puede leer ni validar la regla.
- La regla termina duplicada en 3 servicios.

**DMN (Decision Model and Notation)** las saca a **tablas de decisión** legibles por negocio, versionadas y desplegadas en el clúster igual que los BPMN. La analogía: DMN es a los `if/else` de negocio lo que BPMN es a la orquestación — declarativo, visible, modificable sin tocar servicios.

Regla de reparto:

| Lógica | Vive en |
|---|---|
| Flujo, esperas, reintentos, quién hace qué | BPMN |
| Reglas de negocio evaluables (tablas, umbrales, clasificaciones) | DMN |
| Integración, cálculos complejos, acceso a datos | Workers (Java) |

## 2. Anatomía de una tabla de decisión

Ejemplo: *nivel de riesgo crediticio*.

| # | Score (input) | Ingresos (input) | Riesgo (output) | Tasa (output) |
|---|---|---|---|---|
| 1 | `>= 750` | `-` | `"BAJO"` | `0.12` |
| 2 | `[600..750)` | `> 3000000` | `"MEDIO"` | `0.18` |
| 3 | `[600..750)` | `<= 3000000` | `"ALTO"` | `0.25` |
| 4 | `< 600` | `-` | `"RECHAZAR"` | `null` |

- **Inputs**: expresiones FEEL sobre variables (`score`, `ingresos`). Las celdas usan *unary tests*: `>= 750`, `[600..750)`, `"VIP"`, `-` (cualquiera).
- **Outputs**: valores devueltos (pueden predefinirse valores permitidos).
- Cada fila = una regla. Se evalúan contra las entradas según la **hit policy**.

### Hit policies (las que usarás)

| Policy | Significado | Uso típico |
|---|---|---|
| **U** (Unique) | Solo UNA regla puede coincidir; si coinciden 2 → error | Clasificaciones excluyentes (default y recomendada) |
| **F** (First) | La primera fila que coincida gana (el orden importa) | Reglas con excepciones arriba y catch-all abajo |
| **A** (Any) | Varias pueden coincidir pero deben dar el mismo resultado | Redundancia intencional |
| **C** (Collect) | Devuelve TODAS las coincidencias (lista); con sum/min/max/count agrega | "Todos los descuentos aplicables" |

Consejo: empieza siempre con **Unique**; te obliga a que las filas sean disjuntas y detecta huecos. Pasa a First solo si el patrón "excepciones + default" es más legible.

## 3. DRD: decisiones que dependen de decisiones

Un archivo `.dmn` puede tener varias decisiones conectadas: `Decisión de crédito` ← requiere ← `Nivel de riesgo` y `Capacidad de pago`. Al evaluar la decisión raíz, el motor evalúa primero sus dependencias. Así descompones una decisión gorda en piezas testeables — igual que extraes métodos.

Las entradas del DRD se declaran como **Input Data** (óvalos): documentan qué variables espera recibir del proceso.

## 4. Business rule task: DMN desde BPMN

En el Modeler, una **business rule task** con *Implementation = DMN decision*:

- *Decision ID*: el id de la decisión (p. ej. `decision-credito`)
- *Binding*: latest (o versión fija)
- *Result variable*: `resultadoCredito`

Al ejecutarse, el motor evalúa la decisión con las variables de la instancia; el resultado queda en la variable indicada (un context FEEL: `resultadoCredito.riesgo`, `resultadoCredito.tasa`). **No hay worker involucrado**: la evaluación ocurre en el motor.

También puedes evaluar una decisión desde Java sin proceso (`camunda.newEvaluateDecisionCommand()...`) — útil para exponer la misma regla vía REST o testearla.

## 5. FEEL en DMN: lo que más se usa

```feel
// unary tests en celdas de input
>= 750
[600..750)          // rango: incluye 600, excluye 750
"VIP", "PREMIUM"    // cualquiera de los dos
not("RECHAZADO")
-                   // cualquier valor

// expresiones en outputs
score * 0.8
if ingresos > 5000000 then "ALTA" else "MEDIA"
```

## 6. Buenas prácticas

1. **Nombra inputs/outputs como variables del proceso** — la tabla es parte del contrato.
2. **Cubre todo el dominio**: con Unique, una entrada sin regla coincidente → la decisión falla → incident. Agrega la fila catch-all consciente, no accidental.
3. **Versiona con intención**: desplegar un DMN nuevo afecta a las instancias que lo evalúen después (binding latest). Para cambios regulatorios con fecha, usa binding a versión y coordina.
4. **Testea las tablas** como testeas código: casos límite de cada rango (599, 600, 749, 750...). En el módulo 9 verás cómo automatizarlo.
5. Si una "decisión" necesita llamar servicios o consultar BD → no es DMN, es un worker que **prepara los inputs** y luego una decisión pura.

## Autoevaluación

1. ¿Dónde pones cada una?: (a) "si el cliente lleva >2 años y compra >1M, descuento 5%", (b) "consultar el score en el bureau de crédito", (c) "si rechaza, notificar y archivar".
2. En la tabla de riesgo de arriba, ¿qué pasa con score 750 exacto? ¿Y con score 500 e ingresos null?
3. ¿Cuándo es peligrosa la hit policy First?
4. ¿Por qué "Collect con suma" es perfecta para descuentos acumulables?
5. Negocio quiere cambiar el umbral 750→720 hoy mismo. ¿Qué se despliega y qué NO se despliega?

## Siguiente paso

→ [Lab 8: Scoring de créditos con tablas de decisión](../labs/lab-08-dmn-creditos/LAB.md)
