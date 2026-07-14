# Lab 3 — Registro de usuarios con service tasks

**Módulo:** 3 · **Duración estimada:** 3-4 h · **Código Java:** sí (primer proyecto)

## Objetivo

Construir tu primer microservicio Spring Boot que ejecuta service tasks de un proceso: despliegue automático del BPMN, tres workers encadenados, variables tipadas y tu primer incident provocado desde código.

## Escenario

Proceso de **registro de usuario**:

```
inicio → [Validar datos ⚙] → <¿email válido?>
            ├─ no → fin: Rechazado
            └─ sí → [Crear cuenta ⚙] → [Enviar email de bienvenida ⚙] → fin: Registrado
```

Job types: `registro.validar`, `registro.crear`, `registro.email`.

## Estructura del lab

- [`starter/`](starter/) — proyecto con el BPMN listo y los workers **con TODOs**. Trabaja aquí.
- [`solucion/`](solucion/) — proyecto completo de referencia.

## Parte A — Conocer el starter y arrancar

1. Asegura c8run corriendo (`.\c8run.exe start`).
2. Abre `starter/` en tu IDE y revisa:
   - `pom.xml` → dependencia `camunda-spring-boot-starter`
   - `application.yaml` → conexión a localhost
   - `App.java` → `@Deployment` del BPMN
   - `src/main/resources/bpmn/registro-usuario.bpmn` → ábrelo en el Modeler y localiza los 3 job types
3. Arranca: `mvn spring-boot:run`

✅ **Checkpoint A:** en el log ves el deployment del proceso (`registro-usuario`) y en Operate → Processes aparece "Registro de usuario".

## Parte B — Implementar los workers

Completa los TODOs de `RegistroWorkers.java`:

1. **`registro.validar`**: recibe `@VariablesAsType Usuario` (record con `nombre`, `email`, `edad`). Reglas: email contiene `@` y edad ≥ 18. Devuelve `Map.of("emailValido", boolean, "motivoRechazo", ...)`.
2. **`registro.crear`**: simula crear la cuenta (genera un `usuarioId` tipo `"U-" + UUID`), log, y devuélvelo como variable.
3. **`registro.email`**: recibe `@Variable String email` y `@Variable String usuarioId`; solo loguea el "envío". No devuelve nada (`void`).

Prueba ejecutando una instancia (desde el Modeler o con curl):

```bash
curl -X POST http://localhost:8080/v2/process-instances \
  -H "Content-Type: application/json" \
  -d '{"processDefinitionId": "registro-usuario", "variables": {"nombre": "Ana", "email": "ana@mail.com", "edad": 30}}'
```

✅ **Checkpoint B:**
- Instancia con email válido → termina en `Registrado`; en Operate ves las variables `emailValido`, `usuarioId`.
- Instancia con `"email": "sin-arroba"` → termina en `Rechazado` sin pasar por crear/enviar.
- Los 3 logs aparecen en orden en tu consola.

## Parte C — Provocar fallos y entender retries

1. En el worker `registro.email`, lanza `RuntimeException("SMTP caído")` cuando el email termine en `@falla.com`. Ejecuta una instancia con ese dominio.
2. Observa en la consola los **3 intentos** (retries default) y luego el **incident** en Operate con tu mensaje.
3. Corrige la "causa" (cambia la variable `email` de la instancia desde Operate) y pulsa **Retry** en el incident.

✅ **Checkpoint C:** la instancia rescatada termina en `Registrado`. Explica: ¿por qué el retry NO re-ejecutó `registro.crear`?

## Parte D — Idempotencia (ejercicio de diseño)

El worker `registro.crear` podría ejecutarse dos veces para el mismo job (timeout de lock, caída tras crear pero antes de completar). Modifícalo para que sea idempotente: usa un `ConcurrentHashMap<String,String>` como "base de datos" con el **email como clave natural**; si ya existe, devuelve el `usuarioId` existente en lugar de crear otro.

✅ **Checkpoint D:** ejecuta dos instancias con el mismo email y verifica en logs que la segunda reutiliza el `usuarioId`.

## Para reflexionar

1. ¿Qué pasaría si despliegas **dos réplicas** de esta app apuntando al mismo clúster? ¿Se duplicaría el trabajo? (pruébalo si tienes dudas: `mvn spring-boot:run` en dos terminales)
2. ¿Dónde pondrías la lógica de "reintentar con backoff exponencial": en tu código o en el motor? Investiga `retryBackoff` del fail command (lo verás en el módulo 5).

→ Siguiente: [Módulo 4 — Comunicación con procesos: API y mensajes](../../guias/modulo-04-api-y-mensajes.md)
