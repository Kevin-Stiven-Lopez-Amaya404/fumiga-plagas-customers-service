package co.fumigaplagas.customers.application.port.in;

import co.fumigaplagas.customers.application.port.in.RegisterCustomerUseCase.SiteData;
import co.fumigaplagas.customers.domain.model.Contact;
import co.fumigaplagas.customers.domain.model.Contract;
import co.fumigaplagas.customers.domain.model.Customer;
import co.fumigaplagas.customers.domain.model.Plan;
import co.fumigaplagas.customers.domain.model.Site;
import java.util.List;
import java.util.UUID;

/** HU-ADM-004: ver, filtrar, editar y desactivar clientes; agregar sedes. */
public interface CustomerDirectoryUseCase {

    List<CustomerSummary> search(String text, Customer.Status status, String city);

    CustomerDetail detail(UUID customerId);

    /** chargesVat null: no cambia. */
    void update(UUID customerId, String legalName, String city, String sector, Boolean chargesVat);

    void deactivate(UUID customerId);

    Site addSite(UUID customerId, SiteData site);

    List<Plan> plans();

    record CustomerSummary(UUID id, Customer.Kind kind, String nit, String legalName, String city, Customer.Status status,
                           String planName, int siteCount) {}

    record SiteView(Site site, int stationCount) {}

    record CustomerDetail(Customer customer, List<SiteView> sites, List<Contact> contacts, Contract contract, Plan plan) {}
}
