package co.fumigaplagas.customers.application.port.out;

import co.fumigaplagas.customers.application.port.in.CustomerDirectoryUseCase.CustomerSummary;
import co.fumigaplagas.customers.domain.model.Contact;
import co.fumigaplagas.customers.domain.model.Contract;
import co.fumigaplagas.customers.domain.model.Customer;
import co.fumigaplagas.customers.domain.model.Nit;
import co.fumigaplagas.customers.domain.model.Site;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository {
    boolean existsByNit(Nit nit);

    void insert(Customer customer, List<Site> sites, Contact contact, Contract contract);

    List<CustomerSummary> search(String text, Customer.Status status, String city);

    Optional<Customer> findById(UUID id);

    List<Site> sitesOf(UUID customerId);

    List<Contact> contactsOf(UUID customerId);

    Optional<Contract> activeContractOf(UUID customerId);

    void update(Customer customer);

    void insertSite(Site site);

    Optional<Site> findSite(UUID siteId);
}
