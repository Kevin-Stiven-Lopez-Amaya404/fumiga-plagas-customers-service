package co.fumigaplagas.customers.domain.model;

import co.fumigaplagas.customers.domain.CustomersException;
import java.time.LocalDate;
import java.util.UUID;

/** RN-CUS-04: un solo contrato activo por cliente (lo garantiza tambien un indice unico parcial en BD). */
/** monthlyFeeCop: obsoleto (dueño 2026-12-13), el valor va en cada orden; null en contratos nuevos. */
public record Contract(UUID id, UUID customerId, UUID planId, Long monthlyFeeCop, LocalDate startsOn, LocalDate endsOn,
                       Status status) {
    public enum Status { ACTIVE, ENDED }

    public Contract {
        if (monthlyFeeCop != null && monthlyFeeCop <= 0) throw CustomersException.invalid("CUS_FEE_INVALID", "La cuota mensual debe ser mayor a cero");
        if (startsOn == null || endsOn == null || !endsOn.isAfter(startsOn)) {
            throw CustomersException.invalid("CUS_CONTRACT_DATES", "El fin del contrato debe ser posterior al inicio");
        }
    }
}
