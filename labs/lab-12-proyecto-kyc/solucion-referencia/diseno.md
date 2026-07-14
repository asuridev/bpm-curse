# Diseño de referencia — Onboarding KYC

> Compara tu diseño contra este DESPUÉS de cada hito. No es "la" solución: es UNA solución defendible. Si la tuya difiere pero cumple los requisitos y puedes defenderla, es igual de válida.

## Proceso principal: `onboarding-kyc`

```
inicio (API: POST /onboardings)
 → [Registrar solicitud ⚙ onboarding.registrar]
 → 🤙 call activity "verificacion-documental"  (multi-instance NO: el multi-instance va DENTRO del hijo)
      ├─ ⚡ error DOCUMENTO_FRAUDULENTO → [Reportar a cumplimiento ⚙ onboarding.reportar-fraude] → fin: Rechazado por fraude
      └─ ⚡ error VERIFICACION_EXPIRADA → fin: Expirado
 → [Consultar bureau ⚙ bureau.consultar]        (retries 5, backoff creciente — R5 "a veces se cae")
 → ✉ catch "resultado-bureau" (correlationKey = solicitudId)   [event-based gateway con ⏱ P1D → escalar a revisión manual]
 → ▦ business rule task "Evaluar riesgo" (DMN decision-riesgo → variable riesgo)
 → <XOR riesgo.nivel>
      ├─ "BAJO" → [subproceso Activación]
      ├─ "MEDIO" → [Revisar 👤 analistas, SLA 24h]
      │       ├─ ⏱ boundary NO interrumpiente PT12H → [Recordatorio ⚙]
      │       ├─ ⏱ boundary interrumpiente P1D → escala/rechaza (decisión tuya, documéntala)
      │       └─ aprobada → [subproceso Activación] / rechazada → fin: Rechazado por análisis
      └─ "ALTO" (default) → [Notificar rechazo ⚙] → fin: Rechazado por riesgo

[subproceso Activación]  (embedded: scope de la saga R7)
 → [Crear cuenta ⚙ cuentas.crear]      ⟲ compensación: cuentas.cerrar
 → [Crear tarjeta ⚙ tarjetas.crear]    (retries 3)
      └─ ⚡ error TARJETA_NO_EMITIDA → ⟲ throw compensation → [pasar a revisión manual 👤]
 → [Enviar bienvenida ⚙ onboarding.bienvenida]
 → fin: Cuenta activa

event subprocess (interrumpiente, scope proceso principal)   [R8]
 ✉ start "onboarding-cancelado" (correlationKey = solicitudId)
 → ⟲ throw compensation → fin: Cancelado por cliente
```

## Proceso hijo: `verificacion-documental` (R2-R4, R10)

```
inicio (llamado con: solicitudId, documentos[])
 → multi-instance PARALELO sobre "documentos" (inputElement: documento)
      [Verificar documento ⚙ documentos.verificar]
        resultado por doc: LEGIBLE | ILEGIBLE | FRAUDULENTO
        FRAUDULENTO → el worker lanza bpmnError DOCUMENTO_FRAUDULENTO (sale del multi-instance)
 → <XOR ¿hay ilegibles?>  (FEEL: some d in resultados satisfies d = "ILEGIBLE")
      ├─ no → fin OK
      └─ sí → [Solicitar reenvío ⚙ documentos.solicitar-reenvio]
              → ✉ catch "documentos-reenviados" (correlationKey = solicitudId)
                    [event-based gateway con ⏱ P2D → end error VERIFICACION_EXPIRADA]   ← R4
              → (loop de vuelta al multi-instance; contador de vueltas máx 3 → expira)
```

Notas de diseño que suelen diferenciar un diseño competente de uno experto:

- **R10 → call activity**: la verificación es proceso independiente, versionable y reutilizable; sus "salidas" son fin normal o dos errores BPMN — un contrato limpio.
- El **error end event** en el hijo (`VERIFICACION_EXPIRADA`) burbujea al padre y ahí se decide el destino — el hijo no sabe qué significa expirar para el onboarding.
- El **loop de reenvío** necesita límite (contador) o tienes un proceso potencialmente eterno.
- La espera del bureau usa **event-based gateway** con timer: nunca esperes un webhook sin plan B.
- La **saga (R7)** está contenida en un embedded subprocess: el scope de compensación es claro y el event subprocess de cancelación (R8) también dispara las compensaciones de lo ya hecho.

## Contratos (extracto — el formato importa más que el detalle)

```
documentos.verificar
  IN:  solicitudId (string), documento {url, tipo}
  OUT: resultadoDoc (string: LEGIBLE|ILEGIBLE)     [via outputElement → resultados[]]
  ERRORES: DOCUMENTO_FRAUDULENTO

bureau.consultar
  IN:  solicitudId, documentoIdentidad, pais
  OUT: (ninguna — el resultado llega por mensaje "resultado-bureau")
  MENSAJES QUE PROVOCA: resultado-bureau {score: number} correlationKey=solicitudId

cuentas.crear         OUT: cuentaId          COMPENSADA POR: cuentas.cerrar (IN: cuentaId)
tarjetas.crear        OUT: tarjetaId         ERRORES: TARJETA_NO_EMITIDA
```

## DMN `decision-riesgo` (referencia)

Inputs: `score` (number), `pep` (boolean), `pais` (string). Output: `nivel` (BAJO/MEDIO/ALTO). Hit policy **First** (excepciones arriba):

| # | pep | pais | score | nivel |
|---|---|---|---|---|
| 1 | true | "IR","KP","SY" (alto riesgo) | - | ALTO |
| 2 | true | - | - | MEDIO |
| 3 | false | alto riesgo | - | MEDIO |
| 4 | false | - | >= 700 | BAJO |
| 5 | false | - | [500..700) | MEDIO |
| 6 | - | - | - | ALTO |

(Justificación de First aquí: las filas 1-3 son excepciones regulatorias que dominan sobre el score; documenta la tuya.)

## Métricas R9 (referencia)

- Counter por end event alcanzado (tag `causa`): tasa de rechazo por causa.
- Gauge/consulta de instancias activas por elemento (Operate API o métricas del motor): "cuántos en cada etapa".
- Timer desde `onboarding.registrar` hasta el end: p95 de duración (o calcula sobre los datos exportados a Elasticsearch).
