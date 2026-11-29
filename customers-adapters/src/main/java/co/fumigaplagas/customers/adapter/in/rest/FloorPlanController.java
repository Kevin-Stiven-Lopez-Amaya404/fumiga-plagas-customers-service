package co.fumigaplagas.customers.adapter.in.rest;

import co.fumigaplagas.customers.application.usecase.FloorPlans;
import co.fumigaplagas.customers.domain.CustomersException;
import co.fumigaplagas.platform.web.ErrorEnvelope;
import java.io.IOException;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** HU-ADM-005: plano de la sede (solo ADMIN, /sites/**). Errores de negocio: CustomersController. */
@RestController
public class FloorPlanController {
    private final FloorPlans plans;

    public FloorPlanController(FloorPlans plans) {
        this.plans = plans;
    }

    @PutMapping("/api/v1/sites/{siteId}/floor-plan")
    public ResponseEntity<Void> upload(@PathVariable UUID siteId, @RequestPart("file") MultipartFile file) throws IOException {
        plans.upload(siteId, file.getBytes(), file.getContentType());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/sites/{siteId}/floor-plan")
    public ResponseEntity<byte[]> get(@PathVariable UUID siteId) {
        return plans.get(siteId)
                .map(p -> ResponseEntity.ok().contentType(MediaType.parseMediaType(p.contentType())).cacheControl(CacheControl.noCache()).body(p.image()))
                .orElse(ResponseEntity.notFound().build());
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
