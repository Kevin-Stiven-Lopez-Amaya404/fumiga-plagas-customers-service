package co.fumigaplagas.customers.domain.model;

import co.fumigaplagas.customers.domain.CustomersException;
import java.util.UUID;

public record Contact(UUID id, UUID customerId, String fullName, String role, String email, String phone, boolean primary) {
    public Contact {
        if (fullName == null || fullName.isBlank() || email == null || !email.contains("@")) {
            throw CustomersException.invalid("CUS_CONTACT_INVALID", "El contacto necesita nombre y correo valido");
        }
    }
}
