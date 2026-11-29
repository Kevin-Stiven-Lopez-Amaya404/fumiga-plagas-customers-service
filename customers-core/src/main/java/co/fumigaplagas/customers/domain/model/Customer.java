package co.fumigaplagas.customers.domain.model;

import co.fumigaplagas.customers.domain.CustomersException;
import java.util.UUID;

public record Customer(UUID id, Nit nit, String legalName, String city, String sector, Status status) {

    public enum Status { ACTIVE, INACTIVE }

    public Customer {
        if (legalName == null || legalName.isBlank()) {
            throw CustomersException.invalid("CUS_NAME_REQUIRED", "La razon social es obligatoria");
        }
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    /** RN-CUS-03: al desactivar, operations cancela/reasigna sus ordenes futuras (evento customers.customer.deactivated). */
    public Customer deactivate() {
        if (!isActive()) throw CustomersException.conflict("CUS_ALREADY_INACTIVE", "El cliente ya esta inactivo");
        return new Customer(id, nit, legalName, city, sector, Status.INACTIVE);
    }

    public Customer withData(String legalName, String city, String sector) {
        return new Customer(id, nit, legalName, city, sector, status);
    }
}
