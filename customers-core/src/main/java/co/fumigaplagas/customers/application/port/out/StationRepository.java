package co.fumigaplagas.customers.application.port.out;

import co.fumigaplagas.customers.domain.model.Station;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StationRepository {
    List<Station> findBySite(UUID siteId);

    /** Mayor numero usado para ese tipo en la sede (0 si no hay). */
    int maxNumber(UUID siteId, Station.Type type);

    int countBySite(UUID siteId);

    void insert(Station station);

    Optional<Station> findById(UUID id);

    void update(Station station);
}
