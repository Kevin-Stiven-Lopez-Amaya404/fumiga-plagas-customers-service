package co.fumigaplagas.customers.domain.model;

import co.fumigaplagas.customers.domain.CustomersException;
import java.util.UUID;

public record Site(UUID id, UUID customerId, String name, String address, String city, String propertyType) {
    public Site {
        if (name == null || name.isBlank() || address == null || address.isBlank()) {
            throw CustomersException.invalid("CUS_SITE_INVALID", "La sede necesita nombre y direccion");
        }
    }
}
