package co.fumigaplagas.customers.adapter.out.persistence;

import co.fumigaplagas.customers.application.port.out.FloorPlanStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * RN-CUS-06: la imagen va al disco (FUMIGA_STORAGE_DIR/sites/{siteId}/plan) y su tipo a customers.site.
 * shortcut: disco local como las fotos de operations; pasar a MinIO/S3 al desplegar con mas de una instancia.
 */
public class LocalFloorPlanStore implements FloorPlanStore {
    private final JdbcTemplate jdbc;
    private final Path root;

    public LocalFloorPlanStore(JdbcTemplate jdbc, Path root) {
        this.jdbc = jdbc;
        this.root = root.toAbsolutePath().normalize();
    }

    @Override
    public void save(UUID siteId, byte[] image, String contentType) {
        Path file = file(siteId);
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, image);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el plano", e);
        }
        jdbc.update("UPDATE customers.site SET floor_plan_type = ?, floor_plan_updated_at = now() WHERE id = ?", contentType, siteId);
    }

    @Override
    public Optional<FloorPlan> find(UUID siteId) {
        // La columna es null si la sede nunca tuvo plano (findFirst no admite elementos null)
        var types = jdbc.query("SELECT floor_plan_type FROM customers.site WHERE id = ?", (rs, n) -> rs.getString(1), siteId);
        String type = types.isEmpty() ? null : types.get(0);
        Path file = file(siteId);
        if (type == null || !Files.exists(file)) return Optional.empty();
        try {
            return Optional.of(new FloorPlan(Files.readAllBytes(file), type));
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el plano", e);
        }
    }

    private Path file(UUID siteId) {
        return root.resolve("sites").resolve(siteId.toString()).resolve("plan"); // siteId es UUID: no puede salir de la raiz
    }
}
