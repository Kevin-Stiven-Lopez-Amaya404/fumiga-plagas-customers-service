package co.fumigaplagas.customers.adapter.out.persistence;

import co.fumigaplagas.customers.application.port.in.CustomerDirectoryUseCase.CustomerSummary;
import co.fumigaplagas.customers.application.port.out.CustomerRepository;
import co.fumigaplagas.customers.domain.model.Contact;
import co.fumigaplagas.customers.domain.model.Contract;
import co.fumigaplagas.customers.domain.model.Customer;
import co.fumigaplagas.customers.domain.model.Nit;
import co.fumigaplagas.customers.domain.model.Site;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/** Esquema customers (fumiga-plagas-db/customers). */
public class JdbcCustomerRepository implements CustomerRepository {
    private final JdbcTemplate jdbc;

    public JdbcCustomerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean existsByNit(Nit nit) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM customers.customer WHERE nit = ?)", Boolean.class, nit.value()));
    }

    @Override
    public void insert(Customer c, List<Site> sites, Contact contact, Contract k) {
        jdbc.update("INSERT INTO customers.customer (id, kind, nit, legal_name, city, sector, status, charges_vat) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                c.id(), lower(c.kind()), c.nit().value(), c.legalName(), c.city(), c.sector(), lower(c.status()), c.chargesVat());
        sites.forEach(this::insertSite);
        jdbc.update("""
                INSERT INTO customers.contact (id, customer_id, full_name, role, email, phone, is_primary)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                contact.id(), contact.customerId(), contact.fullName(), contact.role(), contact.email(), contact.phone(),
                contact.primary());
        if (k != null) jdbc.update("""
                INSERT INTO customers.contract (id, customer_id, plan_id, monthly_fee_cop, starts_on, ends_on, status)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                k.id(), k.customerId(), k.planId(), k.monthlyFeeCop(), k.startsOn(), k.endsOn(), lower(k.status()));
    }

    @Override
    public List<CustomerSummary> search(String text, Customer.Status status, String city) {
        StringBuilder sql = new StringBuilder("""
                SELECT c.id, c.kind, c.nit, c.legal_name, c.city, c.status, p.name AS plan_name,
                       (SELECT count(*) FROM customers.site s WHERE s.customer_id = c.id) AS site_count
                FROM customers.customer c
                LEFT JOIN customers.contract k ON k.customer_id = c.id AND k.status = 'active'
                LEFT JOIN customers.plan p ON p.id = k.plan_id
                WHERE 1 = 1""");
        List<Object> args = new ArrayList<>();
        if (text != null) {
            sql.append(" AND (c.legal_name ILIKE ? OR c.nit LIKE ?)");
            args.add("%" + text + "%");
            args.add("%" + text + "%");
        }
        if (status != null) {
            sql.append(" AND c.status = ?");
            args.add(lower(status));
        }
        if (city != null) {
            sql.append(" AND c.city ILIKE ?");
            args.add(city);
        }
        sql.append(" ORDER BY c.legal_name");
        return jdbc.query(sql.toString(), (rs, i) -> new CustomerSummary(
                rs.getObject("id", UUID.class), Customer.Kind.valueOf(rs.getString("kind").toUpperCase(Locale.ROOT)), rs.getString("nit"), rs.getString("legal_name"), rs.getString("city"),
                Customer.Status.valueOf(rs.getString("status").toUpperCase(Locale.ROOT)), rs.getString("plan_name"),
                rs.getInt("site_count")), args.toArray());
    }

    @Override
    public Optional<Customer> findById(UUID id) {
        return jdbc.query("SELECT * FROM customers.customer WHERE id = ?", (rs, i) -> customer(rs), id)
                .stream().findFirst();
    }

    @Override
    public List<Site> sitesOf(UUID customerId) {
        return jdbc.query("SELECT * FROM customers.site WHERE customer_id = ? ORDER BY name", (rs, i) -> site(rs), customerId);
    }

    @Override
    public List<Contact> contactsOf(UUID customerId) {
        return jdbc.query("SELECT * FROM customers.contact WHERE customer_id = ? ORDER BY is_primary DESC, full_name",
                (rs, i) -> new Contact(rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class),
                        rs.getString("full_name"), rs.getString("role"), rs.getString("email"), rs.getString("phone"),
                        rs.getBoolean("is_primary")), customerId);
    }

    @Override
    public Optional<Contract> activeContractOf(UUID customerId) {
        return jdbc.query("SELECT * FROM customers.contract WHERE customer_id = ? AND status = 'active'",
                (rs, i) -> new Contract(rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class),
                        rs.getObject("plan_id", UUID.class), rs.getObject("monthly_fee_cop", Long.class),
                        rs.getDate("starts_on").toLocalDate(), rs.getDate("ends_on").toLocalDate(),
                        Contract.Status.valueOf(rs.getString("status").toUpperCase(Locale.ROOT))), customerId)
                .stream().findFirst();
    }

    @Override
    public void update(Customer c) {
        jdbc.update("UPDATE customers.customer SET legal_name = ?, city = ?, sector = ?, status = ?, charges_vat = ?, updated_at = now() WHERE id = ?",
                c.legalName(), c.city(), c.sector(), lower(c.status()), c.chargesVat(), c.id());
    }

    @Override
    public void insertSite(Site s) {
        jdbc.update("INSERT INTO customers.site (id, customer_id, name, address, city, property_type) VALUES (?, ?, ?, ?, ?, ?)",
                s.id(), s.customerId(), s.name(), s.address(), s.city(), s.propertyType());
    }

    @Override
    public Optional<Site> findSite(UUID siteId) {
        return jdbc.query("SELECT * FROM customers.site WHERE id = ?", (rs, i) -> site(rs), siteId).stream().findFirst();
    }

    private static Customer customer(ResultSet rs) throws SQLException {
        return new Customer(rs.getObject("id", UUID.class), Customer.Kind.valueOf(rs.getString("kind").toUpperCase(Locale.ROOT)),
                new Nit(rs.getString("nit")), rs.getString("legal_name"), rs.getString("city"), rs.getString("sector"),
                Customer.Status.valueOf(rs.getString("status").toUpperCase(Locale.ROOT)), rs.getBoolean("charges_vat"));
    }

    private static Site site(ResultSet rs) throws SQLException {
        return new Site(rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class), rs.getString("name"),
                rs.getString("address"), rs.getString("city"), rs.getString("property_type"));
    }

    private static String lower(Enum<?> e) {
        return e.name().toLowerCase(Locale.ROOT);
    }
}
