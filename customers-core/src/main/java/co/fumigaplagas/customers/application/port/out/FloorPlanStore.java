package co.fumigaplagas.customers.application.port.out;

import java.util.Optional;
import java.util.UUID;

/** RN-CUS-06: el plano (imagen) de cada sede. */
public interface FloorPlanStore {
    void save(UUID siteId, byte[] image, String contentType);

    Optional<FloorPlan> find(UUID siteId);

    record FloorPlan(byte[] image, String contentType) {}
}
