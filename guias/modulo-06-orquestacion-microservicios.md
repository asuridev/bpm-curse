# Módulo 6 — Orquestación de microservicios

## Objetivos de aprendizaje

1. Diseñar la topología: quién despliega el proceso, quién ejecuta workers, quién lo inicia.
2. Definir **contratos** limpios entre proceso y microservicios (job types + variables).
3. Aplicar input/output mappings para no acoplar el proceso a los detalles de cada servicio.
4. Entender el despliegue independiente: versionado del proceso vs. versionado de servicios.

## 1. Topología de referencia

```mermaid
flowchart TB
  subgraph Camunda["Orchestration Cluster (Camunda 8)"]
    P[proceso-compra.bpmn]
  end
  ORQ[servicio "orquestador"<br/>· despliega el BPMN<br/>· expone POST /compras<br/>· NO tiene lógica de negocio]
  INV[ms-inventario<br/>worker: inventario.reservar<br/>worker: inventario.liberar]
  PAG[ms-pagos<br/>worker: pagos.cobrar]
  ENV[ms-envios<br/>worker: envios.despachar]
  ORQ -->|create instance| Camunda
  INV <-->|jobs| Camunda
  PAG <-->|jobs| Camunda
  ENV <-->|jobs| Camunda
```

Decisiones de diseño y su porqué:

- **¿Quién es dueño del BPMN?** El equipo dueño del *proceso de negocio* end-to-end. Suele materializarse en un servicio "orquestador" delgado (o un repo de procesos con CI/CD propio). Los microservicios NO conocen el diagrama: solo conocen *sus* job types.
- **Cada microservicio ejecuta solo sus workers.** `ms-pagos` se suscribe a `pagos.*`; jamás a `inventario.*`. El job type es la frontera de ownership.
- **El proceso no llama servicios por HTTP**: los workers *jalan* trabajo. Si mañana `ms-envios` se reescribe en Go, el proceso no cambia.
- **Los servicios siguen siendo dueños de sus datos.** El proceso solo transporta IDs y resultados. La instancia de proceso NO es la fuente de verdad del inventario ni de los pagos.

## 2. El contrato: job types + variables

Trata cada service task como una **interfaz pública**. Documenta por cada job type:

```
inventario.reservar
  IN:  pedidoId (string), items (list de {sku, cantidad})
  OUT: reservaId (string)
  ERRORES BPMN: SIN_STOCK
```

Reglas que evitan dolores reales:

1. **Nombres de job type namespaced**: `servicio.accion` en minúsculas. El namespace = el servicio dueño.
2. **Variables en camelCase, planas cuando se pueda.** El proceso es la interfaz entre equipos: cambiar el nombre de una variable rompe a otros.
3. **Versiona el contrato, no lo mutes**: si `pagos.cobrar` necesita otra entrada incompatible, crea `pagos.cobrar.v2` y migra el proceso cuando toque (igual que harías con un endpoint REST).
4. **Errores de negocio en el contrato**: qué códigos `bpmnError` puede lanzar cada worker es parte de la interfaz — el proceso debe capturarlos.

## 3. Input/Output mappings: la capa anticorrupción

Sin mappings, todas las variables del proceso viajan a todos los workers y toda salida de un worker contamina la instancia. Con mappings (pestaña *Inputs/Outputs* de cada task):

- **Input mapping**: `target: monto` ← `source: = pedido.total` — el worker recibe `monto` sin conocer la estructura `pedido`.
- **Output mapping**: `target: reservaInventarioId` ← `source: = reservaId` — renombras la salida genérica del worker a algo único en el proceso (evita colisiones cuando dos tasks devuelven `id`).

Piensa en los mappings como el `@Mapper` de MapStruct entre el dominio del proceso y el DTO de cada worker.

## 4. Idempotencia y consistencia (recap aplicado)

En un flujo inventario→pagos→envíos, los puntos delicados:

- Cada worker puede ejecutarse ≥1 vez → claves naturales/idempotency keys en cada servicio (`reservaId` derivado de `pedidoId`, no aleatorio).
- Si `pagos.cobrar` falla definitivamente **después** de reservar stock → hay que **liberar la reserva**. En este módulo lo harás con una ruta explícita de error; en el módulo 7 lo generalizarás con compensaciones (Saga).
- El motor garantiza el *orden* y la *entrega*; tu servicio garantiza el *efecto exactamente-una-vez* a nivel de negocio.

## 5. Despliegue y versionado

- El BPMN se versiona en el clúster: cada deploy con cambios crea la **versión N+1**. Las instancias vivas siguen en su versión; las nuevas usan la última.
- Consecuencia: puedes desplegar el proceso nuevo y los workers nuevos en cualquier orden **si** los job types viejos siguen atendidos mientras haya instancias viejas vivas.
- Checklist antes de eliminar un worker/job type: ¿quedan instancias en versiones que lo usan? (Operate te lo dice).

## 6. Anti-patrones frecuentes

| Anti-patrón | Por qué duele | Alternativa |
|---|---|---|
| Un "worker god-service" que ejecuta todos los types | Reintroduce el monolito | Un servicio = sus types |
| El proceso conoce tablas/DTOs internos de los servicios | Acoplamiento total | Contratos de variables + mappings |
| Lógica de negocio en FEEL gigante dentro del BPMN | Ilegible, intesteable | Workers (o DMN, módulo 8) |
| Microservicios llamándose en cadena Y proceso encima | Dos fuentes de verdad del flujo | El flujo vive en un solo lugar |
| Instancia de proceso como base de datos | Variables enormes, lentitud | IDs en el proceso, datos en los servicios |

## Autoevaluación

1. ¿Por qué el orquestador no debería contener lógica de negocio en sus workers?
2. `inventario.reservar` devolvía `id` y ahora dos tasks del proceso chocan con esa variable. ¿Cómo lo arreglas sin tocar `ms-inventario`?
3. ¿En qué orden despliegas: BPMN v2 (usa `pagos.cobrar.v2`) y el ms-pagos nuevo? ¿Qué debe seguir funcionando mientras tanto?
4. Un pedido reservó stock pero el cobro falló definitivamente. Dibuja la ruta que libera la reserva.
5. ¿Qué hace que un `reservaId = "RSV-" + pedidoId` sea mejor que un UUID aleatorio aquí?

## Siguiente paso

→ [Lab 6: E-commerce con 3 microservicios orquestados](../labs/lab-06-ecommerce/LAB.md)
