package co.fumigaplagas.customers.application.port.in;

import co.fumigaplagas.customers.domain.model.Station;
import java.util.List;
import java.util.UUID;

/** HU-ADM-005: estaciones de una sede (alta con codigo y QR automaticos, ubicacion en plano, cambio de estado). */
public interface StationsUseCase {

    List<Station> list(UUID siteId);

    Station add(UUID siteId, Station.Type type, String zone, String locationDetail, Integer mapX, Integer mapY);

    /** Cliente 2026-12-12: crear una zona con N estaciones de un tipo de golpe (ej. 7 lamparas UV-01..UV-07). */
    List<Station> addMany(UUID siteId, Station.Type type, String zone, int quantity);

    Station update(UUID stationId, Station.Status status, String zone, String locationDetail, Integer mapX, Integer mapY);
}
