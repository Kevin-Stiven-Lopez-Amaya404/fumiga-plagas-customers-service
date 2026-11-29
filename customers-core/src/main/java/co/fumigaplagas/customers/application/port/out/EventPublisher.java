package co.fumigaplagas.customers.application.port.out;

import java.util.Map;

/** Publica eventos de dominio (implementado con Outbox, docs/02-domain/domain-events.md). */
public interface EventPublisher {
    void publish(String type, Map<String, Object> data);
}
