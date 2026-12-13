package co.fumigaplagas.customers.application.usecase;

import co.fumigaplagas.customers.application.port.in.CustomerDirectoryUseCase;
import co.fumigaplagas.customers.application.port.in.RegisterCustomerUseCase.SiteData;
import co.fumigaplagas.customers.application.port.out.CustomerRepository;
import co.fumigaplagas.customers.application.port.out.EventPublisher;
import co.fumigaplagas.customers.application.port.out.PlanRepository;
import co.fumigaplagas.customers.application.port.out.StationRepository;
import co.fumigaplagas.customers.domain.CustomersException;
import co.fumigaplagas.customers.domain.model.Contract;
import co.fumigaplagas.customers.domain.model.Customer;
import co.fumigaplagas.customers.domain.model.Plan;
import co.fumigaplagas.customers.domain.model.Site;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CustomerDirectory implements CustomerDirectoryUseCase {
    private final CustomerRepository customers;
    private final PlanRepository plans;
    private final StationRepository stations;
    private final EventPublisher events;

    public CustomerDirectory(CustomerRepository customers, PlanRepository plans, StationRepository stations,
                             EventPublisher events) {
        this.customers = customers;
        this.plans = plans;
        this.stations = stations;
        this.events = events;
    }

    @Override
    public List<CustomerSummary> search(String text, Customer.Status status, String city) {
        return customers.search(blankToNull(text), status, blankToNull(city));
    }

    @Override
    public CustomerDetail detail(UUID customerId) {
        Customer customer = get(customerId);
        List<SiteView> sites = customers.sitesOf(customerId).stream()
                .map(s -> new SiteView(s, stations.countBySite(s.id()))).toList();
        Contract contract = customers.activeContractOf(customerId).orElse(null);
        Plan plan = contract == null ? null : plans.findById(contract.planId()).orElse(null);
        return new CustomerDetail(customer, sites, customers.contactsOf(customerId), contract, plan);
    }

    @Override
    public void update(UUID customerId, String legalName, String city, String sector, Boolean chargesVat) {
        customers.update(get(customerId).withData(legalName, city, sector, chargesVat));
    }

    @Override
    public void deactivate(UUID customerId) {
        customers.update(get(customerId).deactivate());
        events.publish("customers.customer.deactivated", Map.of("customerId", customerId.toString()));
    }

    @Override
    public Site addSite(UUID customerId, SiteData data) {
        Customer customer = get(customerId);
        if (!customer.isActive()) {
            throw CustomersException.conflict("CUS_CUSTOMER_INACTIVE", "No se agregan sedes a un cliente inactivo");
        }
        Site site = new Site(UUID.randomUUID(), customerId, data.name(), data.address(),
                data.city() == null ? customer.city() : data.city(), data.propertyType());
        customers.insertSite(site);
        return site;
    }

    @Override
    public List<Plan> plans() {
        return plans.findAll();
    }

    private Customer get(UUID id) {
        return customers.findById(id)
                .orElseThrow(() -> CustomersException.notFound("CUS_NOT_FOUND", "Cliente no encontrado"));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
