# Lab 1 — Instalar Camunda 8 Run y ejecutar tu primer proceso

**Módulo:** 1 · **Duración estimada:** 1-2 h · **Código Java:** no (todavía)

## Objetivo

Dejar tu máquina lista para todo el programa: Camunda 8 Run corriendo, Desktop Modeler instalado, y un primer proceso desplegado, ejecutado y observado en Operate.

## Prerrequisitos

- Java 21 en el PATH (`java -version`)
- ~4 GB de RAM libre

## Parte A — Instalar el entorno

1. Descarga **Camunda 8 Run** (8.8.x) para Windows: https://github.com/camunda/camunda/releases → `camunda8-run-8.8.x-windows-x86_64.zip`
2. Descomprime en `C:\camunda8-run\`
3. Descarga e instala **Camunda Desktop Modeler**: https://camunda.com/download/modeler/
4. Arranca el clúster:

```powershell
cd C:\camunda8-run
.\c8run.exe start
```

5. Abre http://localhost:8080 e ingresa con `demo` / `demo`.

✅ **Checkpoint A:** ves la UI unificada con Operate y Tasklist. Ejecuta además:

```bash
curl http://localhost:8080/v2/topology
```

Debe responder JSON con un broker y particiones en estado `healthy`.

## Parte B — Modelar tu primer proceso

Crearás un proceso mínimo de "saludo" 100% automático usando una **script task** (sin necesidad de workers aún).

1. Abre Desktop Modeler → *Create new BPMN diagram (Camunda 8)*.
2. Modela: **Start event** → **Script task** "Generar saludo" → **End event**.
3. Selecciona la script task y en el panel de propiedades:
   - *Implementation*: **FEEL expression**
   - *Expression*: `= "Hola " + nombre + ", bienvenido a Camunda 8"`
   - *Result variable*: `saludo`
4. Selecciona el fondo del diagrama y pon:
   - *Process ID*: `primer-proceso`
   - *Name*: `Primer proceso`
5. Guarda como `primer-proceso.bpmn` en esta carpeta del lab.

> Alternativa: en esta carpeta hay un [`primer-proceso.bpmn`](primer-proceso.bpmn) de referencia; ábrelo en el Modeler y compáralo con el tuyo.

## Parte C — Desplegar y ejecutar

1. En el Modeler, botón **Deploy** (cohete): target `Camunda 8 Self-Managed`, *Cluster endpoint*: `http://localhost:26500`, sin autenticación → Deploy.
2. Botón **Run** (play): variables de entrada:

```json
{ "nombre": "Antonio" }
```

3. Abre **Operate** (http://localhost:8080) → *Processes* → `Primer proceso`.

✅ **Checkpoint C:** la instancia aparece **completada** (el token llegó al end event) y en la pestaña *Variables* ves `nombre` y `saludo` con el texto generado.

## Parte D — Provocar y resolver tu primer incident

Los incidents serán tu día a día operando procesos; provoca uno a propósito:

1. Ejecuta el proceso de nuevo **sin** la variable `nombre` (variables: `{}`).
2. Ve a Operate: la instancia está detenida en la script task con un **incident** (la expresión FEEL no pudo concatenar `null`).
3. En la instancia: pestaña *Variables* → agrega la variable `nombre` con valor `"Rescatada"` → en el incident pulsa **Retry**.

✅ **Checkpoint D:** el incident desaparece y la instancia completa. Acabas de hacer tu primera intervención operativa.

## Parte E — Explorar la API REST

```bash
# crear una instancia por API (lo que harán tus microservicios luego)
curl -X POST http://localhost:8080/v2/process-instances \
  -H "Content-Type: application/json" \
  -d '{"processDefinitionId": "primer-proceso", "variables": {"nombre": "API"}}'
```

✅ **Checkpoint E:** la respuesta incluye `processInstanceKey` y la instancia aparece en Operate.

## Para reflexionar (escríbelo)

1. ¿Dónde quedó guardado el estado de las instancias? (pista: no configuraste ninguna base de datos)
2. En la Parte D el proceso "esperó" indefinidamente sin consumir un hilo tuyo. ¿Cómo implementarías esa espera + reparación en un microservicio sin motor?

## Limpieza

`.\c8run.exe stop` cuando no lo uses. Los datos persisten entre arranques.

→ Siguiente: [Módulo 2 — BPMN 2.0 esencial](../../guias/modulo-02-bpmn-esencial.md)
