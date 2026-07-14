# Cheatsheet Camunda Spring Boot Starter (8.8)

## Dependencias Maven

```xml
<dependency>
  <groupId>io.camunda</groupId>
  <artifactId>camunda-spring-boot-starter</artifactId>
  <version>8.8.3</version> <!-- usa la última 8.8.x -->
</dependency>

<!-- testing (módulo 9) -->
<dependency>
  <groupId>io.camunda</groupId>
  <artifactId>camunda-process-test-spring</artifactId>
  <version>8.8.3</version>
  <scope>test</scope>
</dependency>
```

## Configuración (`application.yaml`)

```yaml
camunda:
  client:
    mode: self-managed              # o: saas
    grpc-address: http://localhost:26500
    rest-address: http://localhost:8080
    worker:
      defaults:
        max-jobs-active: 32         # jobs simultáneos por worker
        stream-enabled: true        # job streaming (menos latencia que polling)
```

Contra un entorno con autenticación (Lab 10) se agrega `camunda.client.auth.*` (client-id, client-secret, token-url).

## Anotaciones clave

```java
@Deployment(resources = "classpath*:/bpmn/**/*.bpmn")   // en una @Configuration o la clase main
public class MiApp { ... }

@Component
public class Workers {

  // Un método = un worker. 'type' debe coincidir con el Task definition type del BPMN
  @JobWorker(type = "enviar-email")
  public void enviarEmail(@Variable String email, @Variable("pedidoId") String id) {
    // al retornar sin excepción el job se completa automáticamente (autoComplete)
  }

  // Devolver un Map (o un objeto) publica variables de salida al proceso
  @JobWorker(type = "calcular-total")
  public Map<String, Object> calcular(@VariablesAsType Pedido pedido) {
    return Map.of("total", pedido.subtotal() * 1.19);
  }

  // Control manual del ciclo de vida
  @JobWorker(type = "tarea-manual", autoComplete = false)
  public void manual(JobClient client, ActivatedJob job) {
    client.newCompleteCommand(job).variables(Map.of("ok", true)).send();
  }
}
```

## Errores desde un worker

```java
import io.camunda.spring.client.exception.CamundaError;

// Error DE NEGOCIO → lo captura un error boundary event en el BPMN
throw CamundaError.bpmnError("TARJETA_RECHAZADA", "Fondos insuficientes");

// Fallo TÉCNICO controlado → decrementa retries y deja mensaje en Operate
throw CamundaError.jobError("Timeout llamando al PSP", Map.of(), job.getRetries() - 1);

// Cualquier otra excepción no capturada → fail del job con retries - 1;
// al llegar retries a 0 → incident en Operate
```

## CamundaClient programático (inyectable)

```java
private final CamundaClient client;

// iniciar instancia
client.newCreateInstanceCommand()
      .bpmnProcessId("proceso-pedido").latestVersion()
      .variables(Map.of("pedidoId", "P-001"))
      .send().join();

// publicar mensaje (correlación)
client.newPublishMessageCommand()
      .messageName("pago-confirmado")
      .correlationKey("P-001")
      .variables(Map.of("montoPagado", 150_000))
      .send().join();
```

## Reglas prácticas

- **Idempotencia**: un job puede entregarse más de una vez (timeout + reintento). Diseña los workers para que repetir no duplique efectos.
- **Variables pequeñas**: el estado del proceso no es una base de datos; guarda IDs, no documentos.
- `type` de los jobs: usa un naming consistente (`servicio.accion`, p. ej. `pagos.capturar`).
- No bloquees hilos del worker con esperas largas: para "esperar algo" usa mensajes o timers en el proceso.
