# Lab 2 — Proceso de aprobación de solicitudes de compra

**Módulo:** 2 · **Duración estimada:** 2-3 h · **Código Java:** no

## Objetivo

Modelar, desplegar y operar un proceso realista con decisión automática/manual, formulario y timer. Al final sabrás leer cualquier diagrama BPMN básico y operar user tasks en Tasklist.

## Escenario de negocio

La empresa procesa **solicitudes de compra**:

- Monto ≤ $1.000: aprobación automática.
- Monto > $1.000: la aprueba un gerente en Tasklist.
- Si el gerente no decide en **2 días** (para probar usarás 2 minutos), la solicitud se marca como vencida.
- En todos los casos se notifica el resultado (por ahora, una script task que arma el mensaje).

## Parte A — Modelar

Crea `solicitud-compra.bpmn` (Process ID: `solicitud-compra`) con esta estructura:

```
inicio → [Registrar datos (script)] → <XOR ¿monto > 1000?>
   ├─ no (default) ────────────────────────────────┐
   └─ sí → [Aprobar solicitud (user task + timer boundary 2 min)]
              ├─ completada → <XOR ¿aprobada?>
              │       ├─ sí ──────────────────────┤
              │       └─ no → [fin: rechazada]
              └─ timer → [fin: vencida]
   └────────→ [Notificar resultado (script)] → [fin: procesada]
```

Detalles de configuración:

1. **Script task "Registrar datos"**: expression `= "SOL-" + string(monto)` → result variable `numeroSolicitud`.
2. **XOR "¿Requiere aprobación?"**: salida "sí" con condición `= monto > 1000`; salida "no" como **default flow**.
3. **User task "Aprobar solicitud"**:
   - Crea un **Camunda Form** (Modeler → *Create new form*) con: campo texto `numeroSolicitud` (readonly), número `monto` (readonly), checkbox `aprobada`, textarea `comentario`. Enlázalo a la tarea.
   - *Assignment* → *Candidate groups*: `gerentes`.
4. **Timer boundary event** (interrumpiente) sobre la user task: tipo *Duration*, valor `PT2M`.
5. **XOR "¿Aprobada?"**: condición `= aprobada = true` para "sí"; default → end "Rechazada".
6. Tres end events con nombres distintos: `Procesada`, `Rechazada`, `Vencida` (los nombres te dirán en Operate cómo terminó cada instancia).

✅ **Checkpoint A:** el Modeler no muestra ningún problema (panel inferior de *problems*) y visualmente el flujo se lee de izquierda a derecha.

## Parte B — Desplegar y probar los tres caminos

Con c8run arriba, despliega desde el Modeler y ejecuta **tres instancias**:

| Instancia | Variables de inicio | Acción | Resultado esperado |
|---|---|---|---|
| 1 | `{"monto": 500}` | ninguna | Termina sola en `Procesada` |
| 2 | `{"monto": 5000}` | En Tasklist: claim → marcar `aprobada` → completar | `Procesada` |
| 3 | `{"monto": 8000}` | No hacer nada 2 minutos | `Vencida` |

Para la instancia 2: abre http://localhost:8080 → Tasklist → verás "Aprobar solicitud" → *Assign to me* → llena el formulario → *Complete*.

✅ **Checkpoint B:** en Operate, las tres instancias completadas, cada una en su end event correcto. Abre la instancia 2 y verifica que existen las variables `aprobada` y `comentario` provenientes del formulario.

## Parte C — Ejercicios de refuerzo (obligatorios)

1. **Cuarta ruta:** ejecuta una instancia con `{"monto": 5000}` y recházala desde Tasklist (checkbox sin marcar). Confirma end `Rechazada`.
2. **Rompe el XOR:** quita temporalmente el default flow del primer gateway y ejecuta con `{"monto": null}`. Observa el incident en Operate, entiende el mensaje, restaura el default flow y redespliega. Nota que la instancia rota quedó en la **versión anterior** del proceso: cancélala desde Operate.
3. **Paralelo:** agrega tras "Registrar datos" un gateway paralelo que, además del flujo actual, ejecute en paralelo una script task "Auditar" (`= "auditado"` → `auditoria`). Ciérralo antes de "Notificar resultado". Verifica con el monto 500 que ambas ramas corren.

✅ **Checkpoint C:** puedes explicar (en voz alta o por escrito) el recorrido del token en cada una de las 4 rutas, incluyendo qué pasa con el timer cuando la tarea se completa antes de 2 minutos.

## Para reflexionar

1. El timer boundary era *interrumpiente*. ¿Qué modelarías con uno **no interrumpiente** en este proceso? (p. ej. recordatorio al gerente al día 1 sin cancelar la tarea)
2. ¿Qué información le darías a negocio si te preguntan "¿cuántas solicitudes vencen sin decisión?" — ¿dónde la ves hoy?

## Archivos de referencia

- [`solucion/solicitud-compra.bpmn`](solucion/solicitud-compra.bpmn) — modelo resuelto (ábrelo en el Modeler para comparar)
- [`solucion/aprobar-solicitud.form`](solucion/aprobar-solicitud.form) — formulario enlazado por `formId`; despliégalo junto con el BPMN (el Modeler permite seleccionar ambos archivos en el mismo deploy)

→ Siguiente: [Módulo 3 — Primer Job Worker con Spring Boot](../../guias/modulo-03-job-workers-spring.md)
