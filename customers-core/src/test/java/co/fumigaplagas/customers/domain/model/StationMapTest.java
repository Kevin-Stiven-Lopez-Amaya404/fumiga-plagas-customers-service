package co.fumigaplagas.customers.domain.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import co.fumigaplagas.customers.domain.CustomersException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StationMapTest {
    private static Station at(Integer x, Integer y) {
        return new Station(UUID.randomUUID(), UUID.randomUUID(), Station.Type.EC, "EC-01", null, null, "FP-1", Station.Status.ACTIVE, x, y);
    }

    @Test
    void laPosicionVaEnPorMilDelPlano() {
        assertDoesNotThrow(() -> at(0, 1000));
        assertDoesNotThrow(() -> at(null, null)); // sin ubicar todavia
        assertEquals("CUS_MAP_RANGE", assertThrows(CustomersException.class, () -> at(1001, 10)).code());
        assertEquals("CUS_MAP_RANGE", assertThrows(CustomersException.class, () -> at(10, -1)).code());
    }
}
