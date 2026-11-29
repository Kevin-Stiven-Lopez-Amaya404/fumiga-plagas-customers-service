package co.fumigaplagas.customers.adapter.out.persistence;

import co.fumigaplagas.customers.application.port.out.StationRepository;
import co.fumigaplagas.customers.domain.model.Station;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

public class JdbcStationRepository implements StationRepository {
    private static final RowMapper<Station> MAPPER = (rs, i) -> new Station(rs.getObject("id", UUID.class),
            rs.getObject("site_id", UUID.class), Station.Type.valueOf(rs.getString("type")), rs.getString("code"),
            rs.getString("zone"), rs.getString("location_detail"), rs.getString("qr_code"),
            Station.Status.valueOf(rs.getString("status").toUpperCase(Locale.ROOT)),
            (Integer) rs.getObject("map_x"), (Integer) rs.getObject("map_y"));

    private final JdbcTemplate jdbc;

    public JdbcStationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Station> findBySite(UUID siteId) {
        return jdbc.query("SELECT * FROM customers.station WHERE site_id = ? ORDER BY type, code", MAPPER, siteId);
    }

    @Override
    public int maxNumber(UUID siteId, Station.Type type) {
        Integer max = jdbc.queryForObject(
                "SELECT max(CAST(substring(code FROM 4) AS int)) FROM customers.station WHERE site_id = ? AND type = ?",
                Integer.class, siteId, type.name());
        return max == null ? 0 : max;
    }

    @Override
    public int countBySite(UUID siteId) {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM customers.station WHERE site_id = ? AND status <> 'retired'",
                Integer.class, siteId);
        return n == null ? 0 : n;
    }

    @Override
    public void insert(Station s) {
        jdbc.update("""
                INSERT INTO customers.station (id, site_id, type, code, zone, location_detail, qr_code, status, map_x, map_y)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
                s.id(), s.siteId(), s.type().name(), s.code(), s.zone(), s.locationDetail(), s.qrCode(),
                s.status().name().toLowerCase(Locale.ROOT), s.mapX(), s.mapY());
    }

    @Override
    public Optional<Station> findById(UUID id) {
        return jdbc.query("SELECT * FROM customers.station WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public void update(Station s) {
        jdbc.update("""
                UPDATE customers.station SET zone = ?, location_detail = ?, status = ?, map_x = ?, map_y = ?, updated_at = now()
                WHERE id = ?""",
                s.zone(), s.locationDetail(), s.status().name().toLowerCase(Locale.ROOT), s.mapX(), s.mapY(), s.id());
    }
}
