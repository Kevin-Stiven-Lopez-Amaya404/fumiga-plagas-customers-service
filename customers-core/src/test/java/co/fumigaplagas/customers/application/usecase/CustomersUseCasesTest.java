package co.fumigaplagas.customers.application.usecase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.fumigaplagas.customers.application.port.in.RegisterCustomerUseCase.Command;
import co.fumigaplagas.customers.application.port.in.RegisterCustomerUseCase.ContactData;
import co.fumigaplagas.customers.application.port.in.RegisterCustomerUseCase.SiteData;
import co.fumigaplagas.customers.domain.CustomersException;
import co.fumigaplagas.customers.domain.model.Customer;
import co.fumigaplagas.customers.domain.model.Nit;
import co.fumigaplagas.customers.domain.model.Station;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CustomersUseCasesTest {
    private final InMemoryCustomers db = new InMemoryCustomers();
    private final RegisterCustomer register = new RegisterCustomer(db.customerRepo, db.planRepo, db.eventBus);
    private final CustomerDirectory directory = new CustomerDirectory(db.customerRepo, db.planRepo, db.stationRepo, db.eventBus);
    private final ManageStations stations = new ManageStations(db.stationRepo, db.customerRepo, db.eventBus);

    private Command command(String nit, List<SiteData> sites, String plan, LocalDate end) {
        return new Command(null, nit, "Empresa Ejemplo S.A.", "Bogota", "Alimentos", sites,
                new ContactData("Carlos Mendoza", "Jefe de Mantenimiento", "carlos@empresa.co", "3001234567"),
                null, plan, 6_800_000L, LocalDate.of(2026, 1, 1), end);
    }

    private Command valid() {
        return command("9001234567", List.of(new SiteData("Bodega 42", "Parque Industrial Norte", null, "Bodega")),
                "PREMIUM_INDUSTRIAL", LocalDate.of(2026, 12, 31));
    }

    @Test
    void registraClienteConSedeContactoYContratoYPublicaEventos() {
        UUID id = register.register(valid());
        var detail = directory.detail(id);
        assertEquals("900.123.456-7", detail.customer().nit().value());
        assertEquals(1, detail.sites().size());
        assertEquals("Bogota", detail.sites().get(0).site().city());
        assertEquals("Premium Industrial", detail.plan().name());
        assertEquals(List.of("customers.customer.created", "customers.contract.activated"), db.events);
    }

    @Test
    void rn_cus_01_nitDuplicadoEsConflicto() {
        register.register(valid());
        var e = assertThrows(CustomersException.class, () -> register.register(valid()));
        assertEquals("CUS_NIT_TAKEN", e.code());
    }

    @Test
    void unaCasaSeRegistraConCedulaSinPlanNiContratoYSinIva() {
        UUID id = register.register(new Command(Customer.Kind.PERSON, "1.077.724.241", "Ana Perez", "Neiva", null,
                List.of(new SiteData("Casa", "Calle 12 # 12-09", null, "Casa")),
                new ContactData("Ana Perez", null, "ana@correo.co", "3000000000"), null, null, null, null, null));
        var d = directory.detail(id);
        assertEquals("1077724241", d.customer().nit().value());
        assertEquals(Customer.Kind.PERSON, d.customer().kind());
        assertFalse(d.customer().chargesVat());
        assertNull(d.contract());
        assertEquals(List.of("customers.customer.created"), db.events);
        assertTrue(register.register(command("9001234567", List.of(new SiteData("B", "C", null, null)), null, null)) != null); // empresa sin plan
        assertEquals("CUS_CC_INVALID", assertThrows(CustomersException.class, () -> Nit.parse("12", Customer.Kind.PERSON)).code());
        assertEquals("CUS_CONTRACT_INVALID", assertThrows(CustomersException.class,
                () -> register.register(command("8001234567", List.of(new SiteData("B", "C", null, null)), "PREMIUM_INDUSTRIAL", null))).code());
    }

    @Test
    void nitConFormatoInvalidoSeRechaza() {
        assertEquals("CUS_NIT_INVALID", assertThrows(CustomersException.class, () -> Nit.parse("12-34")).code());
    }

    @Test
    void sinSedesPlanDesconocidoOFechasMalasSeRechazan() {
        assertEquals("CUS_SITE_REQUIRED", assertThrows(CustomersException.class,
                () -> register.register(command("9001234567", List.of(), "PREMIUM_INDUSTRIAL", LocalDate.of(2026, 12, 31)))).code());
        var sites = List.of(new SiteData("Bodega 42", "Calle 1", null, null));
        assertEquals("CUS_PLAN_UNKNOWN", assertThrows(CustomersException.class,
                () -> register.register(command("9001234567", sites, "ORO", LocalDate.of(2026, 12, 31)))).code());
        assertEquals("CUS_CONTRACT_DATES", assertThrows(CustomersException.class,
                () -> register.register(command("9001234567", sites, "PREMIUM_INDUSTRIAL", LocalDate.of(2025, 12, 31)))).code());
    }

    @Test
    void rn_cus_03_desactivarDosVecesEsConflictoYNoSeAgreganSedesNiEstaciones() {
        UUID id = register.register(valid());
        UUID siteId = directory.detail(id).sites().get(0).site().id();
        directory.deactivate(id);
        assertEquals(Customer.Status.INACTIVE, db.customers.get(id).status());
        assertTrue(db.events.contains("customers.customer.deactivated"));
        assertEquals("CUS_ALREADY_INACTIVE", assertThrows(CustomersException.class, () -> directory.deactivate(id)).code());
        assertEquals("CUS_CUSTOMER_INACTIVE", assertThrows(CustomersException.class,
                () -> directory.addSite(id, new SiteData("Sede Norte", "Calle 2", null, null))).code());
        assertEquals("CUS_CUSTOMER_INACTIVE", assertThrows(CustomersException.class,
                () -> stations.add(siteId, Station.Type.EC, null, null, null, null)).code());
    }

    @Test
    void rn_cus_02_codigoConsecutivoPorTipoYQrUnico() {
        UUID siteId = directory.detail(register.register(valid())).sites().get(0).site().id();
        Station ec1 = stations.add(siteId, Station.Type.EC, "Perimetro", "Muelle 1", 10, 20);
        Station ec2 = stations.add(siteId, Station.Type.EC, "Perimetro", "Muelle 2", null, null);
        Station uv1 = stations.add(siteId, Station.Type.UV, "Produccion", null, null, null);
        assertEquals("EC-01", ec1.code());
        assertEquals("EC-02", ec2.code());
        assertEquals("UV-01", uv1.code());
        assertTrue(ec1.qrCode().startsWith("FP-") && !ec1.qrCode().equals(ec2.qrCode()));
        assertEquals(3, stations.list(siteId).size());
    }

    @Test
    void cliente_2026_12_12_zonaConVariasEstacionesDeGolpe() {
        UUID siteId = directory.detail(register.register(valid())).sites().get(0).site().id();
        stations.add(siteId, Station.Type.UV, "Cocina", null, null, null);
        List<Station> lamps = stations.addMany(siteId, Station.Type.UV, " Bodega ", 7);
        assertEquals(List.of("UV-02", "UV-03", "UV-04", "UV-05", "UV-06", "UV-07", "UV-08"), lamps.stream().map(Station::code).toList());
        assertTrue(lamps.stream().allMatch(s -> s.zone().equals("Bodega")));
        assertEquals("CUS_ZONE_REQUIRED", assertThrows(CustomersException.class, () -> stations.addMany(siteId, Station.Type.EC, " ", 2)).code());
        assertEquals("CUS_BATCH_SIZE", assertThrows(CustomersException.class, () -> stations.addMany(siteId, Station.Type.EC, "Patio", 51)).code());
    }

    @Test
    void rn_cus_05_estacionRetiradaNoSeReactiva() {
        UUID siteId = directory.detail(register.register(valid())).sites().get(0).site().id();
        Station ec = stations.add(siteId, Station.Type.EC, null, null, null, null);
        assertEquals(Station.Status.DAMAGED, stations.update(ec.id(), Station.Status.DAMAGED, null, null, null, null).status());
        stations.update(ec.id(), Station.Status.RETIRED, null, null, null, null);
        assertEquals("CUS_STATION_RETIRED", assertThrows(CustomersException.class,
                () -> stations.update(ec.id(), Station.Status.ACTIVE, null, null, null, null)).code());
    }

    @Test
    void sedeOEstacionInexistenteEsNotFound() {
        assertEquals(CustomersException.Kind.NOT_FOUND,
                assertThrows(CustomersException.class, () -> stations.list(UUID.randomUUID())).kind());
        assertEquals(CustomersException.Kind.NOT_FOUND,
                assertThrows(CustomersException.class, () -> directory.detail(UUID.randomUUID())).kind());
    }
}
