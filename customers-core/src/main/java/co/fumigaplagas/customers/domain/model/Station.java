package co.fumigaplagas.customers.domain.model;

import co.fumigaplagas.customers.domain.CustomersException;
import java.util.UUID;

/** Estacion de monitoreo de una sede. RN-CUS-02 (codigo TIPO-NN unico en la sede, QR unico global) y RN-CUS-05 (estados). */
public record Station(UUID id, UUID siteId, Type type, String code, String zone, String locationDetail, String qrCode,
                      Status status, Integer mapX, Integer mapY) {

    /** EC = cebo roedores, UV = luz UV voladores, TP = pegamento rastreros. */
    public enum Type { EC, UV, TP }

    public enum Status { ACTIVE, DAMAGED, MISSING, RETIRED }

    /** RN-CUS-06: la posicion en el plano va en por mil del ancho y del alto del plano (0 a 1000). */
    public static final int MAP_SCALE = 1000;

    public Station {
        if (outOfMap(mapX) || outOfMap(mapY)) {
            throw CustomersException.invalid("CUS_MAP_RANGE", "La posicion en el plano va de 0 a " + MAP_SCALE + " (por mil)");
        }
    }

    private static boolean outOfMap(Integer v) {
        return v != null && (v < 0 || v > MAP_SCALE);
    }

    public static String codeFor(Type type, int number) {
        return String.format("%s-%02d", type.name(), number);
    }

    public static String newQrCode() {
        return "FP-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    public Station update(Status newStatus, String zone, String locationDetail, Integer mapX, Integer mapY) {
        if (status == Status.RETIRED && newStatus != Status.RETIRED) {
            throw CustomersException.conflict("CUS_STATION_RETIRED", "Una estacion retirada no se reactiva; crea una nueva");
        }
        return new Station(id, siteId, type, code, zone, locationDetail, qrCode, newStatus, mapX, mapY);
    }
}
