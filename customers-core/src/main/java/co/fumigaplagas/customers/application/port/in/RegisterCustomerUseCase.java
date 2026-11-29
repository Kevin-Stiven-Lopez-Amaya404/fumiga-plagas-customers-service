package co.fumigaplagas.customers.application.port.in;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** HU-ADM-003: crear un cliente con sus sedes, contacto principal, plan y contrato. */
public interface RegisterCustomerUseCase {

    UUID register(Command command);

    record Command(String nit, String legalName, String city, String sector, List<SiteData> sites, ContactData contact,
                   String planCode, long monthlyFeeCop, LocalDate startsOn, LocalDate endsOn) {}

    record SiteData(String name, String address, String city, String propertyType) {}

    record ContactData(String fullName, String role, String email, String phone) {}
}
