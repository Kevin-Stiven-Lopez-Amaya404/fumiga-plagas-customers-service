package co.fumigaplagas.customers.application.usecase;

import co.fumigaplagas.customers.application.port.in.RegisterCustomerUseCase;
import co.fumigaplagas.customers.application.port.out.CustomerRepository;
import co.fumigaplagas.customers.application.port.out.EventPublisher;
import co.fumigaplagas.customers.application.port.out.PlanRepository;
import co.fumigaplagas.customers.domain.CustomersException;
import co.fumigaplagas.customers.domain.model.Contact;
import co.fumigaplagas.customers.domain.model.Contract;
import co.fumigaplagas.customers.domain.model.Customer;
import co.fumigaplagas.customers.domain.model.Nit;
import co.fumigaplagas.customers.domain.model.Plan;
import co.fumigaplagas.customers.domain.model.Site;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RegisterCustomer implements RegisterCustomerUseCase {
    private final CustomerRepository customers;
    private final PlanRepository plans;
    private final EventPublisher events;

    public RegisterCustomer(CustomerRepository customers, PlanRepository plans, EventPublisher events) {
        this.customers = customers;
        this.plans = plans;
        this.events = events;
    }

    @Override
    public UUID register(Command c) {
        Customer.Kind kind = c.kind() == null ? Customer.Kind.COMPANY : c.kind();
        Nit nit = Nit.parse(c.nit(), kind);
        if (customers.existsByNit(nit)) {
            throw CustomersException.conflict("CUS_NIT_TAKEN", "Ya existe un cliente con el documento " + nit.value());
        }
        if (c.sites() == null || c.sites().isEmpty()) {
            throw CustomersException.invalid("CUS_SITE_REQUIRED", "El cliente necesita al menos una sede");
        }
        if (c.contact() == null) {
            throw CustomersException.invalid("CUS_CONTACT_REQUIRED", "El cliente necesita un contacto principal");
        }
        Plan plan = c.planCode() == null || c.planCode().isBlank() ? null : plans.findByCode(c.planCode())
                .orElseThrow(() -> CustomersException.invalid("CUS_PLAN_UNKNOWN", "Plan desconocido: " + c.planCode()));
        if (plan != null && (c.monthlyFeeCop() == null || c.monthlyFeeCop() <= 0 || c.startsOn() == null || c.endsOn() == null)) {
            throw CustomersException.invalid("CUS_CONTRACT_INVALID", "Con plan van la cuota mensual y las fechas del contrato");
        }

        UUID id = UUID.randomUUID();
        boolean vat = c.chargesVat() != null ? c.chargesVat() : kind == Customer.Kind.COMPANY;
        Customer customer = new Customer(id, kind, nit, c.legalName().trim(), c.city(), c.sector(), Customer.Status.ACTIVE, vat);
        List<Site> sites = c.sites().stream()
                .map(s -> new Site(UUID.randomUUID(), id, s.name(), s.address(), s.city() == null ? c.city() : s.city(),
                        s.propertyType()))
                .toList();
        var ct = c.contact();
        Contact contact = new Contact(UUID.randomUUID(), id, ct.fullName(), ct.role(), ct.email(), ct.phone(), true);
        Contract contract = plan == null ? null : new Contract(UUID.randomUUID(), id, plan.id(), c.monthlyFeeCop(), c.startsOn(),
                c.endsOn(), Contract.Status.ACTIVE);

        customers.insert(customer, sites, contact, contract);
        events.publish("customers.customer.created", Map.of("customerId", id.toString(), "nit", nit.value(),
                "legalName", customer.legalName()));
        if (contract != null) events.publish("customers.contract.activated", Map.of("customerId", id.toString(),
                "contractId", contract.id().toString(), "planCode", plan.code(), "frequency", plan.frequency().name(),
                "startsOn", contract.startsOn().toString(), "endsOn", contract.endsOn().toString()));
        return id;
    }
}
