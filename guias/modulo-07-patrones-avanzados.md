# Módulo 7 — Patrones avanzados de BPMN y el patrón Saga

## Objetivos de aprendizaje

1. Estructurar procesos grandes: **embedded subprocess** vs **call activity**.
2. Procesar colecciones con **multi-instance** (paralelo y secuencial).
3. Reaccionar a eventos globales con **event subprocess**.
4. Implementar transacciones distribuidas con **compensación** (patrón **Saga**).

## 1. Subprocesos: organizar y delimitar

### Embedded subprocess

Un rectángulo que agrupa actividades **dentro del mismo proceso**. No es (solo) estética: crea un **alcance (scope)**:

- Un **error boundary event** sobre el subproceso captura errores de *cualquier* actividad interna.
- Un **timer boundary** sobre el subproceso limita la duración de *todo* el bloque.
- Las variables pueden mapearse hacia dentro/fuera.

Úsalo para: "todo este bloque tiene el mismo manejo de errores/plazo".

### Call activity

Invoca **otro proceso BPMN desplegado** (por `processId`). Es la función reutilizable del mundo BPMN:

- El proceso hijo se versiona y despliega independiente → otro equipo puede ser su dueño.
- *Propagate all variables* o mapeos explícitos (recomendado: explícitos, es un contrato).
- En Operate navegas del padre al hijo.

Úsalo para: procesos reutilizables ("verificación de identidad" llamada desde onboarding, recuperación de cuenta, etc.).

Regla: ¿lo reutilizarías desde otro proceso o lo despliega otro equipo? → call activity. ¿Solo necesitas un scope de error/tiempo? → embedded.

## 2. Multi-instance: procesar colecciones

Cualquier actividad (task, subprocess, call activity) puede marcarse multi-instance:

- **Paralelo** (|||): una instancia de la actividad por elemento, todas a la vez.
- **Secuencial** (≡): una tras otra.

Configuración (panel *Multi-instance*):

```
Input collection:  = items            (lista en variables del proceso)
Input element:     item               (variable local por iteración)
Output collection: resultados         (opcional: recolecta salidas)
Output element:    = resultadoItem    (qué guardar de cada iteración)
```

Ejemplos reales: pedir aprobación a N aprobadores en paralelo, procesar cada línea del pedido, llamar a un servicio por cada documento.

Con **completion condition** (FEEL) puedes terminar antes: `= numberOfCompletedInstances >= 2` ("con 2 aprobaciones basta").

Ojo: cada elemento de la colección genera actividad real en el motor. ¿10.000 elementos? Considera un solo worker que procese el lote, o particiona.

## 3. Event subprocess: "en cualquier momento puede pasar X"

Un subproceso especial (borde punteado) dentro de un proceso/subproceso que **no está conectado al flujo**: se activa cuando ocurre su evento de inicio, en cualquier punto del scope:

- **Message event subprocess interrumpiente**: "si llega `orden-cancelada`, aborta todo lo que esté pasando y compensa".
- **Timer no interrumpiente**: "cada 24 h sin terminar, notifica al supervisor" (el proceso sigue).
- **Error**: manejo centralizado de un error lanzado en cualquier task del scope.

Es el `@ExceptionHandler` global de tu proceso: evita dibujar el mismo boundary event sobre 8 tareas.

## 4. El patrón Saga con compensación

### El problema

Reservar vuelo + hotel + auto = transacción distribuida sin 2PC posible. Si el auto falla, hay que **deshacer** hotel y vuelo. En el Lab 6 lo hiciste a mano con una ruta explícita (`inventario.liberar`); eso no escala con 3+ pasos: la maraña de rutas de deshacer crece cuadráticamente.

### La solución BPMN: compensation events

1. A cada actividad "que deja huella" le adjuntas un **compensation boundary event** conectado (flecha punteada) a su **actividad compensadora**: `Reservar vuelo ⟲ Cancelar vuelo`.
2. En el punto de fallo lanzas un **compensation throw event** (intermedio o de fin).
3. El motor ejecuta las compensaciones de **todas las actividades ya completadas**, en orden inverso, automáticamente. Las no ejecutadas no se compensan.

```mermaid
flowchart LR
  S((inicio)) --> V[Reservar vuelo]
  V --> H[Reservar hotel]
  H --> A[Reservar auto]
  A --> E((fin ok))
  A -. error AUTO_NO_DISPONIBLE .-> C[⟲ throw compensation]
  C --> EF((fin: viaje cancelado))
  V -.compensada por.-> CV[Cancelar vuelo]
  H -.compensada por.-> CH[Cancelar hotel]
```

El motor lleva la contabilidad de qué se completó — tú solo declaras el "deshacer" de cada paso. Esto es una implementación de libro del patrón **Saga (orquestada)**, con la ventaja de que la lógica de la saga es *visible* en el diagrama.

### Detalles finos

- El handler de compensación es una actividad normal (service task con su worker: `viajes.cancelar-vuelo`).
- La compensación necesita datos (el `reservaVueloId`): guárdalos como variables al completar la actividad original.
- Compensar también puede fallar → los workers compensadores merecen retries generosos e idempotencia estricta.
- Semántica de negocio: compensar NO es rollback (el email de confirmación ya salió); es una **acción de negocio inversa** (email de disculpa, reembolso). Diseña cada compensación con negocio.

## 5. Terminate end event

Un end event "T" (terminate) mata **toda la instancia** inmediatamente, incluidas ramas paralelas activas (sin compensar nada). Úsalo con cuidado: tras un throw de compensación exitoso está bien terminar normal; terminate es para "no tiene sentido seguir con nada de esto".

## Autoevaluación

1. ¿Embedded subprocess o call activity para: (a) verificación KYC reutilizada por 3 procesos, (b) bloque de 4 tareas que comparten un timeout de 1 h?
2. "Necesito 2 de 3 aprobaciones de gerentes". Configura el multi-instance (tipo, colección, completion condition).
3. ¿Por qué un event subprocess con mensaje `orden-cancelada` es mejor que 8 message boundary events?
4. En la saga de viaje, el auto falla cuando vuelo y hotel ya están reservados pero ¿qué se compensa si el fallo ocurre ANTES de reservar hotel?
5. ¿Por qué "cancelar vuelo" debe ser idempotente y qué pasa si su worker agota los retries?

## Siguiente paso

→ [Lab 7: Saga de reserva de viaje con compensaciones](../labs/lab-07-saga-viajes/LAB.md)
