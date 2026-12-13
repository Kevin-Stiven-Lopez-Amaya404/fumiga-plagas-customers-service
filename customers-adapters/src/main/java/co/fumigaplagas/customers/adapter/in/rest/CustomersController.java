package co.fumigaplagas.customers.adapter.in.rest;

import co.fumigaplagas.customers.application.port.in.CustomerDirectoryUseCase;
import co.fumigaplagas.customers.application.port.in.CustomerDirectoryUseCase.CustomerDetail;
import co.fumigaplagas.customers.application.port.in.CustomerDirectoryUseCase.CustomerSummary;
import co.fumigaplagas.customers.application.port.in.RegisterCustomerUseCase;
import co.fumigaplagas.customers.application.port.in.RegisterCustomerUseCase.ContactData;
import co.fumigaplagas.customers.application.port.in.RegisterCustomerUseCase.SiteData;
import co.fumigaplagas.customers.application.port.in.StationsUseCase;
import co.fumigaplagas.customers.domain.CustomersException;
import co.fumigaplagas.customers.domain.model.Customer;
import co.fumigaplagas.customers.domain.model.Plan;
import co.fumigaplagas.customers.domain.model.Site;
import co.fumigaplagas.customers.domain.model.Station;
import co.fumigaplagas.platform.security.AuthUser;
import co.fumigaplagas.platform.web.ErrorEnvelope;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API del dominio customers (docs/07-api). Solo ADMIN (SecurityConfig). Cada escritura corre en una transaccion:
 * el caso de uso es puro y la transaccion es responsabilidad del adaptador de entrada.
 */
@RestController
@RequestMapping("/api/v1")
public class CustomersController {
    private final RegisterCustomerUseCase register;
    private final CustomerDirectoryUseCase directory;
    private final StationsUseCase stations;
    private final TransactionTemplate tx;

    public CustomersController(RegisterCustomerUseCase register, CustomerDirectoryUseCase directory,
                               StationsUseCase stations, TransactionTemplate tx) {
        this.register = register;
        this.directory = directory;
        this.stations = stations;
        this.tx = tx;
    }

    // ---------- DTOs ----------
    public record SiteRequest(@NotBlank String name, @NotBlank String address, String city, String propertyType) {
        SiteData toData() { return new SiteData(name, address, city, propertyType); }
    }

    public record ContactRequest(@NotBlank String fullName, String role, @NotBlank @Email String email, String phone) {}

    /** Cobro por servicio (2026-12-13): plan y contrato opcionales; kind PERSON = cedula en nit. */
    public record CreateCustomerRequest(Customer.Kind kind, @NotBlank String nit, @NotBlank String legalName, @NotBlank String city,
                                        String sector, @NotEmpty List<@Valid SiteRequest> sites,
                                        @NotNull @Valid ContactRequest contact, Boolean chargesVat, String planCode,
                                        @Positive Long monthlyFeeCop, LocalDate startsOn, LocalDate endsOn) {}

    public record UpdateCustomerRequest(@NotBlank String legalName, @NotBlank String city, String sector, Boolean chargesVat) {}

    public record StationRequest(@NotNull Station.Type type, String zone, String locationDetail, Integer mapX, Integer mapY) {}

    public record StationBatchRequest(@NotNull Station.Type type, String zone, int quantity) {}

    public record UpdateStationRequest(Station.Status status, String zone, String locationDetail, Integer mapX, Integer mapY) {}

    // ---------- Clientes (HU-ADM-003, HU-ADM-004) ----------
    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, UUID> create(@Valid @RequestBody CreateCustomerRequest r) {
        var cmd = new RegisterCustomerUseCase.Command(r.kind(), r.nit(), r.legalName(), r.city(), r.sector(),
                r.sites().stream().map(SiteRequest::toData).toList(),
                new ContactData(r.contact().fullName(), r.contact().role(), r.contact().email(), r.contact().phone()),
                r.chargesVat(), r.planCode(), r.monthlyFeeCop(), r.startsOn(), r.endsOn());
        return Map.of("id", tx.execute(s -> register.register(cmd)));
    }

    @GetMapping("/customers")
    public List<CustomerSummary> search(@RequestParam(required = false) String q,
                                        @RequestParam(required = false) Customer.Status status,
                                        @RequestParam(required = false) String city) {
        return directory.search(q, status, city);
    }

    /** Portal del cliente (Stitch "Perfil"): su empresa, plan, contrato y solo las sedes que su usuario puede ver (RN-IAM-02). */
    @GetMapping("/customers/mine")
    public CustomerDetail mine(@AuthenticationPrincipal AuthUser user) {
        if (user == null || user.customerId() == null) throw new AccessDeniedException("Solo para clientes");
        CustomerDetail d = directory.detail(user.customerId());
        return new CustomerDetail(d.customer(), d.sites().stream().filter(s -> user.canSee(s.site().id())).toList(),
                d.contacts(), d.contract(), d.plan());
    }

    @GetMapping("/customers/{id}")
    public CustomerDetail detail(@PathVariable UUID id) {
        return directory.detail(id);
    }

    @PatchMapping("/customers/{id}")
    public ResponseEntity<Void> update(@PathVariable UUID id, @Valid @RequestBody UpdateCustomerRequest r) {
        tx.executeWithoutResult(s -> directory.update(id, r.legalName(), r.city(), r.sector(), r.chargesVat()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/customers/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        tx.executeWithoutResult(s -> directory.deactivate(id));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/customers/{id}/sites")
    @ResponseStatus(HttpStatus.CREATED)
    public Site addSite(@PathVariable UUID id, @Valid @RequestBody SiteRequest r) {
        return tx.execute(s -> directory.addSite(id, r.toData()));
    }

    @GetMapping("/plans")
    public List<Plan> plans() {
        return directory.plans();
    }

    // ---------- Estaciones (HU-ADM-005) ----------
    @GetMapping("/sites/{siteId}/stations")
    public List<Station> stations(@PathVariable UUID siteId) {
        return stations.list(siteId);
    }

    @PostMapping("/sites/{siteId}/stations")
    @ResponseStatus(HttpStatus.CREATED)
    public Station addStation(@PathVariable UUID siteId, @Valid @RequestBody StationRequest r) {
        return tx.execute(s -> stations.add(siteId, r.type(), r.zone(), r.locationDetail(), r.mapX(), r.mapY()));
    }

    @PostMapping("/sites/{siteId}/stations/batch")
    @ResponseStatus(HttpStatus.CREATED)
    public List<Station> addStations(@PathVariable UUID siteId, @Valid @RequestBody StationBatchRequest r) {
        return tx.execute(s -> stations.addMany(siteId, r.type(), r.zone(), r.quantity()));
    }

    @PatchMapping("/stations/{id}")
    public Station updateStation(@PathVariable UUID id, @RequestBody UpdateStationRequest r) {
        return tx.execute(s -> stations.update(id, r.status(), r.zone(), r.locationDetail(), r.mapX(), r.mapY()));
    }

    @ExceptionHandler(CustomersException.class)
    ResponseEntity<ErrorEnvelope> domainError(CustomersException e) {
        HttpStatus status = switch (e.kind()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case INVALID -> HttpStatus.UNPROCESSABLE_ENTITY;
        };
        return ResponseEntity.status(status).body(ErrorEnvelope.of(e.code(), e.getMessage()));
    }
}
