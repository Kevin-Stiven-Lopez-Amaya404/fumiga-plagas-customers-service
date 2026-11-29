package co.fumigaplagas.customers.adapter.out.persistence;

import co.fumigaplagas.customers.application.port.out.PlanRepository;
import co.fumigaplagas.customers.domain.model.Plan;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

public class JdbcPlanRepository implements PlanRepository {
    private static final RowMapper<Plan> MAPPER = (rs, i) -> new Plan(rs.getObject("id", UUID.class), rs.getString("code"),
            rs.getString("name"), Plan.Frequency.valueOf(rs.getString("frequency").toUpperCase(Locale.ROOT)),
            rs.getInt("certificate_validity_days"), rs.getLong("base_fee_cop"));

    private final JdbcTemplate jdbc;

    public JdbcPlanRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Plan> findAll() {
        return jdbc.query("SELECT * FROM customers.plan ORDER BY name", MAPPER);
    }

    @Override
    public Optional<Plan> findByCode(String code) {
        return jdbc.query("SELECT * FROM customers.plan WHERE code = ?", MAPPER, code).stream().findFirst();
    }

    @Override
    public Optional<Plan> findById(UUID id) {
        return jdbc.query("SELECT * FROM customers.plan WHERE id = ?", MAPPER, id).stream().findFirst();
    }
}
