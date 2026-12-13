package co.fumigaplagas.customers.application.port.in;

import co.fumigaplagas.customers.domain.model.Customer;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** HU-ADM-003: crear un cliente con sus sedes y contacto principal; plan y contrato son opcionales (cobro por servicio, 2026-12-13). */
public interface RegisterCustomerUseCase {

    UUID register(Command command);

    /** kind null = empresa; chargesVat null = segun kind (empresa si, persona no); planCode null = sin contrato. */
    record Command(Customer.Kind kind, String nit, String legalName, String city, String sector, List<SiteData> sites,
                   ContactData contact, Boolean chargesVat, String planCode, Long monthlyFeeCop, LocalDate startsOn,
                   LocalDate endsOn) {}

    record SiteData(String name, String address, String city, String propertyType) {}

    record ContactData(String fullName, String role, String email, String phone) {}
}
