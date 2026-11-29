package co.fumigaplagas.customers.application.usecase;

import co.fumigaplagas.customers.application.port.out.CustomerRepository;
import co.fumigaplagas.customers.application.port.out.FloorPlanStore;
import co.fumigaplagas.customers.application.port.out.FloorPlanStore.FloorPlan;
import co.fumigaplagas.customers.domain.CustomersException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** HU-ADM-005 (plano de la sede) y RN-CUS-06: el plano es una imagen PNG, JPEG o WebP de hasta 5 MB. */
public final class FloorPlans {
    public static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final Set<String> TYPES = Set.of("image/png", "image/jpeg", "image/webp");

    private final CustomerRepository customers;
    private final FloorPlanStore store;

    public FloorPlans(CustomerRepository customers, FloorPlanStore store) {
        this.customers = customers;
        this.store = store;
    }

    public void upload(UUID siteId, byte[] image, String contentType) {
        customers.findSite(siteId).orElseThrow(() -> CustomersException.notFound("CUS_SITE_NOT_FOUND", "Sede no encontrada"));
        if (contentType == null || !TYPES.contains(contentType)) {
            throw CustomersException.invalid("CUS_PLAN_TYPE", "El plano debe ser una imagen PNG, JPEG o WebP");
        }
        if (image == null || image.length == 0 || image.length > MAX_BYTES) {
            throw CustomersException.invalid("CUS_PLAN_SIZE", "El plano debe pesar entre 1 byte y 5 MB");
        }
        store.save(siteId, image, contentType);
    }

    public Optional<FloorPlan> get(UUID siteId) {
        return store.find(siteId);
    }
}
