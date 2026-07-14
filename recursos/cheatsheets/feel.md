# Cheatsheet FEEL (Friendly Enough Expression Language)

FEEL es el lenguaje de expresiones de Camunda 8: condiciones de gateways, mapeo de variables (input/output mappings), tablas DMN y propiedades dinámicas. Las expresiones en el Modeler empiezan con `=`.

## Tipos y literales

```feel
"texto"            // string
42, 3.14           // number
true, false        // boolean
[1, 2, 3]          // list
{monto: 100, moneda: "USD"}   // context (equivale a un objeto/Map)
null
date("2026-07-14")
duration("PT5M")   // 5 minutos (ISO-8601)
```

## Acceso a variables

```feel
pedido.total                 // campo de un objeto
items[1]                     // OJO: índice desde 1, no 0
items[precio > 100]          // filtrar lista
count(items)                 // tamaño
```

## Condiciones típicas de gateway

```feel
= monto > 1000
= estado = "APROBADO"                  // igualdad con UN solo =
= monto > 1000 and pais = "CO"
= riesgo in ["ALTO", "CRITICO"]
= aprobadores != null and count(aprobadores) >= 2
```

## Strings y números

```feel
upper case("hola")                     // "HOLA"
contains(email, "@")
string(42)                             // "42"
number("42")                           // 42
substring(texto, 1, 3)
string length(texto)
```

## Listas

```feel
sum([1,2,3])                           // 6
some x in riesgos satisfies x = "ALTO" // ¿alguno?
every x in pagos satisfies x.ok        // ¿todos?
[for x in items return x.precio]       // map
```

## Fechas y duraciones (timers)

```feel
now()
today() + duration("P3D")              // en 3 días
date and time(fechaLimite) < now()
```

Timers en BPMN: duración `PT15M` (15 min), `P2D` (2 días); ciclo `R3/PT10S` (3 repeticiones cada 10 s); cron también soportado en timer cycles.

## Manejo de nulls (frecuente fuente de incidents)

```feel
= if cliente = null then "desconocido" else cliente.nombre
= monto != null and monto > 0          // FEEL no lanza NPE: null > 0 da null (falsy)
```

Un gateway exclusivo sin ninguna condición verdadera y sin default flow → **incident**. Pon siempre default flow.

## Probar expresiones

Playground oficial: https://feel.camunda.io — pega la expresión y variables de prueba.
