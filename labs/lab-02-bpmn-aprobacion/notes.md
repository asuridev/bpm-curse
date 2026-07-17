# Notes — Lab 2 (Proceso de aprobación de solicitudes de compra)

Aclaraciones y conclusiones propias de este laboratorio.

## Parte A — Timers en BPMN

**Pregunta:** ¿Qué tipos de timer existen en Camunda 8 y cuándo se usa cada uno?

**Conclusión:**

> Un timer no es "un" elemento: se define por **dos ejes independientes**. Primero **dónde se coloca** (start, intermediate catch, boundary interrumpiente, boundary no interrumpiente, event subprocess) — eso decide *qué le hace al token*. Segundo **cómo se expresa el tiempo** (`timeDate`, `timeDuration`, `timeCycle`) — eso decide *cuándo dispara*. El timer de este lab (`PT2M` en un boundary interrumpiente sobre "Aprobar solicitud") es **una sola casilla** de esa matriz.

### Matices importantes

1. **Eje 1 — cómo se expresa el tiempo.** Solo hay tres formas:

   | Tipo | Sintaxis | Significa | Ejemplo |
   |---|---|---|---|
   | **Date** (`timeDate`) | ISO-8601, instante absoluto | "el día X a la hora Y" | `2026-08-01T09:00:00Z` |
   | **Duration** (`timeDuration`) | ISO-8601, duración | "dentro de tanto, contando desde ahora" | `PT2M`, `P2D` |
   | **Cycle** (`timeCycle`) | repetición ISO-8601 o cron | "cada tanto, N veces" | `R3/PT1H`, `0 0 9-17 * * MON-FRI` |

   Regla mnemotécnica: **fecha = momento fijo · duración = a partir de ahora · ciclo = repetición**.

2. **Trampa clásica de ISO-8601: la `T`.** Todo empieza con `P` (period) y la `T` separa la parte de fecha de la de hora:

   ```
   PT2M   → 2 minutos      P2M   → ¡2 MESES!
   PT2H   → 2 horas        P2D   → 2 días
   P2DT4H → 2 días y 4 horas
   ```

   Si tu timer de "2 minutos" no dispara nunca, revisa que no hayas escrito `P2M`.

3. **El valor puede ser una expresión FEEL**, no solo texto fijo. Así el SLA lo trae el negocio en una variable en vez de estar quemado en el diagrama:

   ```feel
   = duration("PT" + string(minutosSla) + "M")   → duración calculada
   = date and time(fechaLimite)                  → fecha límite que vino en las variables
   = @"PT2M"                                     → literal FEEL, equivale al PT2M de este lab
   ```

4. **Eje 2 — dónde se coloca.** Cada posición trata al token distinto (ejemplos aplicados a `solicitud-compra`):

   | Posición | Qué le hace al token | Tiempo admitido | Ejemplo en este proceso |
   |---|---|---|---|
   | **Start event** | crea instancias solo, sin que nadie llame la API | Date, Cycle | barrido cada mañana laboral (`0 0 8 * * MON-FRI`) que revisa solicitudes pendientes |
   | **Intermediate catch** | pausa el token en mitad del flujo y lo suelta al vencer | Date, Duration | esperar 24 h antes de reintentar "Notificar resultado" |
   | **Boundary interrumpiente** | **cancela** la actividad y desvía el token | Date, Duration | **el del lab**: `PT2M` sobre "Aprobar solicitud" → end `Vencida` |
   | **Boundary no interrumpiente** | dispara una rama **paralela**; la actividad sigue viva | Date, Duration, **Cycle** | recordatorio al gerente al día 1 (`R2/P1D`) sin matarle la tarea |
   | **Event subprocess** | igual (interrumpiente o no), pero a nivel de **todo el proceso** | Date, Duration, Cycle | SLA global: 5 días desde el inicio (`P5D`) → escalar a dirección |

5. **La distinción que más se confunde: interrumpiente vs no interrumpiente.** Se ve en el borde del círculo (sólido vs punteado) y cambia por completo la semántica:

   ```
   Interrumpiente (borde sólido) — el del lab:
     [Aprobar solicitud] ──(⏰ PT2M)──> [fin: Vencida]
        ↑ la tarea SE CANCELA, desaparece de Tasklist. El token SALE de ahí.

   No interrumpiente (borde punteado) — la pregunta de "Para reflexionar":
     [Aprobar solicitud] ──(⏰ R2/P1D)··> [Enviar recordatorio]
        ↑ la tarea SIGUE VIVA y asignable. NACE un segundo token en paralelo.
   ```

   Es decir: **interrumpiente sustituye, no interrumpiente añade**. La pregunta 1 de "Para reflexionar" se responde así: el recordatorio al gerente al día 1 debe ser **no interrumpiente**, porque cancelar la tarea que estás recordando sería absurdo.

6. **Qué pasa si el gerente completa la tarea antes de los 2 minutos** (Checkpoint C): el timer **se arma cuando el token entra** a la actividad y **muere con ella**. Si la tarea se completa a los 30 s, el timer se cancela y nunca dispara. El reloj **no** se pausa ni se reanuda: no hay "quedaban 90 s".

7. **`Cycle` solo se repite donde tiene sentido.** En un boundary **interrumpiente** el primer disparo ya cancela la actividad → no hay segunda vuelta, así que `R3/PT1H` no aporta nada. La repetición es para **start events** y **boundaries no interrumpientes** (los recordatorios).

8. **Operación y pruebas.**
   - En Operate el timer aparece como un **job programado con su *due date***: ahí ves cuándo va a disparar.
   - Por eso el lab usa `PT2M` en vez del `P2D` real: el timer se prueba **esperando**, y nadie espera 2 días.
   - Cambiar el `PT2M` obliga a **redesplegar**: nace una versión nueva. Las instancias en vuelo siguen con el timer de **su** versión (justo lo que verás en el ejercicio C2 con la instancia rota que queda en la versión anterior).

> En el Módulo 3 en adelante estos mismos timers son la base de **reintentos y SLAs** desde Java: el `PT2M` deja de ser un número escrito a mano en el Modeler y pasa a venir de configuración o de las variables del proceso.
