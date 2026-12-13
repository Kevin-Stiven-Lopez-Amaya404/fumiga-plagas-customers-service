package co.fumigaplagas.customers.application.usecase;

import co.fumigaplagas.customers.application.port.in.CustomerDirectoryUseCase.CustomerSummary;
import co.fumigaplagas.customers.application.port.out.CustomerRepository;
import co.fumigaplagas.customers.application.port.out.EventPublisher;
import co.fumigaplagas.customers.application.port.out.PlanRepository;
import co.fumigaplagas.customers.application.port.out.StationRepository;
import co.fumigaplagas.customers.domain.model.Contact;
import co.fumigaplagas.customers.domain.model.Contract;
import co.fumigaplagas.customers.domain.model.Customer;
import co.fumigaplagas.customers.domain.model.Nit;
import co.fumigaplagas.customers.domain.model.Plan;
import co.fumigaplagas.customers.domain.model.Site;
import co.fumigaplagas.customers.domain.model.Station;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Fakes en memoria de los puertos de salida, para probar los casos de uso sin BD. */
final class InMemoryCustomers {
    final Map<UUID, Customer> customers = new HashMap<>();
    final List<Site> sites = new ArrayList<>();
    final List<Contact> contacts = new ArrayList<>();
    final List<Contract> contracts = new ArrayList<>();
    final Map<UUID, Station> stations = new HashMap<>();
    final List<String> events = new ArrayList<>();
    final Plan premium = new Plan(UUID.randomUUID(), "PREMIUM_INDUSTRIAL", "Premium Industrial", Plan.Frequency.BIWEEKLY, 180, 1_450_000);

    final CustomerRepository customerRepo = new CustomerRepository() {
        @Override public boolean existsByNit(Nit nit) { return customers.values().stream().anyMatch(c -> c.nit().equals(nit)); }
        @Override public void insert(Customer c, List<Site> s, Contact ct, Contract k) {
            customers.put(c.id(), c); sites.addAll(s); contacts.add(ct); if (k != null) contracts.add(k);
        }
        @Override public List<CustomerSummary> search(String text, Customer.Status status, String city) { return List.of(); }
        @Override public Optional<Customer> findById(UUID id) { return Optional.ofNullable(customers.get(id)); }
        @Override public List<Site> sitesOf(UUID id) { return sites.stream().filter(s -> s.customerId().equals(id)).toList(); }
        @Override public List<Contact> contactsOf(UUID id) { return contacts.stream().filter(c -> c.customerId().equals(id)).toList(); }
        @Override public Optional<Contract> activeContractOf(UUID id) { return contracts.stream().filter(c -> c.customerId().equals(id)).findFirst(); }
        @Override public void update(Customer c) { customers.put(c.id(), c); }
        @Override public void insertSite(Site s) { sites.add(s); }
        @Override public Optional<Site> findSite(UUID id) { return sites.stream().filter(s -> s.id().equals(id)).findFirst(); }
    };

    final PlanRepository planRepo = new PlanRepository() {
        @Override public List<Plan> findAll() { return List.of(premium); }
        @Override public Optional<Plan> findByCode(String code) { return premium.code().equals(code) ? Optional.of(premium) : Optional.empty(); }
        @Override public Optional<Plan> findById(UUID id) { return premium.id().equals(id) ? Optional.of(premium) : Optional.empty(); }
    };

    final StationRepository stationRepo = new StationRepository() {
        @Override public List<Station> findBySite(UUID siteId) { return stations.values().stream().filter(s -> s.siteId().equals(siteId)).toList(); }
        @Override public int maxNumber(UUID siteId, Station.Type type) {
            return findBySite(siteId).stream().filter(s -> s.type() == type)
                    .mapToInt(s -> Integer.parseInt(s.code().substring(3))).max().orElse(0);
        }
        @Override public int countBySite(UUID siteId) { return findBySite(siteId).size(); }
        @Override public void insert(Station s) { stations.put(s.id(), s); }
        @Override public Optional<Station> findById(UUID id) { return Optional.ofNullable(stations.get(id)); }
        @Override public void update(Station s) { stations.put(s.id(), s); }
    };

    final EventPublisher eventBus = (type, data) -> events.add(type);
}
