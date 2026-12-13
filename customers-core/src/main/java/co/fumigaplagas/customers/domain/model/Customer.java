package co.fumigaplagas.customers.domain.model;

import co.fumigaplagas.customers.domain.CustomersException;
import java.util.UUID;

/**
 * kind: empresa (NIT) o persona (cedula en nit), p. ej. una casa que se fumiga una vez (cobro por servicio, 2026-12-13).
 * chargesVat: al cobro de cada servicio se le suma IVA (por defecto empresa si, persona no).
 */
public record Customer(UUID id, Kind kind, Nit nit, String legalName, String city, String sector, Status status, boolean chargesVat) {

    public enum Status { ACTIVE, INACTIVE }

    public enum Kind { COMPANY, PERSON }

    public Customer {
        if (legalName == null || legalName.isBlank()) {
            throw CustomersException.invalid("CUS_NAME_REQUIRED", "El nombre o razon social es obligatorio");
        }
        if (kind == null) kind = Kind.COMPANY;
        if (nit.company() != (kind == Kind.COMPANY)) {
            throw kind == Kind.COMPANY
                    ? CustomersException.invalid("CUS_NIT_INVALID", "El NIT debe tener el formato NNN.NNN.NNN-D")
                    : CustomersException.invalid("CUS_CC_INVALID", "La cedula debe tener de 5 a 12 digitos");
        }
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    /** RN-CUS-03: al desactivar, operations cancela/reasigna sus ordenes futuras (evento customers.customer.deactivated). */
    public Customer deactivate() {
        if (!isActive()) throw CustomersException.conflict("CUS_ALREADY_INACTIVE", "El cliente ya esta inactivo");
        return new Customer(id, kind, nit, legalName, city, sector, Status.INACTIVE, chargesVat);
    }

    /** chargesVat null: no cambia. */
    public Customer withData(String legalName, String city, String sector, Boolean chargesVat) {
        return new Customer(id, kind, nit, legalName, city, sector, status, chargesVat == null ? this.chargesVat : chargesVat);
    }
}
