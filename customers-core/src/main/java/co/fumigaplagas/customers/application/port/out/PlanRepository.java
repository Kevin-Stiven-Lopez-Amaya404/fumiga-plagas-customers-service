package co.fumigaplagas.customers.application.port.out;

import co.fumigaplagas.customers.domain.model.Plan;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlanRepository {
    List<Plan> findAll();

    Optional<Plan> findByCode(String code);

    Optional<Plan> findById(UUID id);
}
