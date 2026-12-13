package co.fumigaplagas.customers.application.usecase;

import co.fumigaplagas.customers.application.port.in.StationsUseCase;
import co.fumigaplagas.customers.application.port.out.CustomerRepository;
import co.fumigaplagas.customers.application.port.out.EventPublisher;
import co.fumigaplagas.customers.application.port.out.StationRepository;
import co.fumigaplagas.customers.domain.CustomersException;
import co.fumigaplagas.customers.domain.model.Site;
import co.fumigaplagas.customers.domain.model.Station;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ManageStations implements StationsUseCase {
    private final StationRepository stations;
    private final CustomerRepository customers;
    private final EventPublisher events;

    public ManageStations(StationRepository stations, CustomerRepository customers, EventPublisher events) {
        this.stations = stations;
        this.customers = customers;
        this.events = events;
    }

    @Override
    public List<Station> list(UUID siteId) {
        site(siteId);
        return stations.findBySite(siteId);
    }

    @Override
    public Station add(UUID siteId, Station.Type type, String zone, String locationDetail, Integer mapX, Integer mapY) {
        Site site = site(siteId);
        boolean active = customers.findById(site.customerId()).map(c -> c.isActive()).orElse(false);
        if (!active) {
            throw CustomersException.conflict("CUS_CUSTOMER_INACTIVE", "No se agregan estaciones a un cliente inactivo");
        }
        if (type == null) throw CustomersException.invalid("CUS_STATION_TYPE", "Indica el tipo de estacion (EC, UV o TP)");
        // RN-CUS-02: el codigo es el siguiente numero libre de ese tipo en la sede.
        String code = Station.codeFor(type, stations.maxNumber(siteId, type) + 1);
        Station station = new Station(UUID.randomUUID(), siteId, type, code, zone, locationDetail, Station.newQrCode(),
                Station.Status.ACTIVE, mapX, mapY);
        stations.insert(station);
        publishChanged(station);
        return station;
    }

    public static final int MAX_BATCH = 50;

    @Override
    public List<Station> addMany(UUID siteId, Station.Type type, String zone, int quantity) {
        if (zone == null || zone.isBlank()) throw CustomersException.invalid("CUS_ZONE_REQUIRED", "Escribe el nombre de la zona");
        if (quantity < 1 || quantity > MAX_BATCH) {
            throw CustomersException.invalid("CUS_BATCH_SIZE", "Se agregan de 1 a " + MAX_BATCH + " estaciones a la vez");
        }
        return java.util.stream.IntStream.range(0, quantity).mapToObj(i -> add(siteId, type, zone.trim(), null, null, null)).toList();
    }

    @Override
    public Station update(UUID stationId, Station.Status status, String zone, String locationDetail, Integer mapX,
                          Integer mapY) {
        Station current = stations.findById(stationId)
                .orElseThrow(() -> CustomersException.notFound("CUS_STATION_NOT_FOUND", "Estacion no encontrada"));
        Station updated = current.update(status == null ? current.status() : status, zone, locationDetail, mapX, mapY);
        stations.update(updated);
        publishChanged(updated);
        return updated;
    }

    private Site site(UUID siteId) {
        return customers.findSite(siteId)
                .orElseThrow(() -> CustomersException.notFound("CUS_SITE_NOT_FOUND", "Sede no encontrada"));
    }

    private void publishChanged(Station s) {
        events.publish("customers.station.changed", Map.of("stationId", s.id().toString(), "siteId", s.siteId().toString(),
                "type", s.type().name(), "code", s.code(), "qrCode", s.qrCode(), "status", s.status().name()));
    }
}
