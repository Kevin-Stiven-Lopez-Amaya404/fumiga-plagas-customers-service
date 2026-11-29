package co.fumigaplagas.customers.domain.model;

import java.util.UUID;

/** Catalogo de planes (decision 2026-11-28): frecuencia de visitas y vigencia del certificado. */
public record Plan(UUID id, String code, String name, Frequency frequency, int certificateValidityDays, long baseFeeCop) {
    public enum Frequency { WEEKLY, BIWEEKLY, MONTHLY }
}
