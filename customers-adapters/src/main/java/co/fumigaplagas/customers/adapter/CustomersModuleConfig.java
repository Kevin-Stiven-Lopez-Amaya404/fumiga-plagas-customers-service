package co.fumigaplagas.customers.adapter;

import co.fumigaplagas.customers.adapter.out.persistence.JdbcCustomerRepository;
import co.fumigaplagas.customers.adapter.out.persistence.JdbcPlanRepository;
import co.fumigaplagas.customers.adapter.out.persistence.JdbcStationRepository;
import co.fumigaplagas.customers.adapter.out.persistence.LocalFloorPlanStore;
import co.fumigaplagas.customers.application.port.in.CustomerDirectoryUseCase;
import co.fumigaplagas.customers.application.port.in.RegisterCustomerUseCase;
import co.fumigaplagas.customers.application.port.in.StationsUseCase;
import co.fumigaplagas.customers.application.port.out.EventPublisher;
import co.fumigaplagas.customers.application.usecase.CustomerDirectory;
import co.fumigaplagas.customers.application.usecase.FloorPlans;
import co.fumigaplagas.customers.application.usecase.ManageStations;
import co.fumigaplagas.customers.application.usecase.RegisterCustomer;
import co.fumigaplagas.platform.outbox.JdbcOutbox;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/** Wiring del modulo customers. */
@Configuration
public class CustomersModuleConfig {

    @Bean
    JdbcCustomerRepository customerRepository(JdbcTemplate jdbc) { return new JdbcCustomerRepository(jdbc); }

    @Bean
    JdbcPlanRepository planRepository(JdbcTemplate jdbc) { return new JdbcPlanRepository(jdbc); }

    @Bean
    JdbcStationRepository stationRepository(JdbcTemplate jdbc) { return new JdbcStationRepository(jdbc); }

    @Bean
    EventPublisher customersEvents(JdbcTemplate jdbc, ObjectMapper json) {
        JdbcOutbox outbox = new JdbcOutbox(jdbc, json, "customers");
        return outbox::record;
    }

    @Bean
    RegisterCustomerUseCase registerCustomer(JdbcCustomerRepository c, JdbcPlanRepository p, EventPublisher customersEvents) {
        return new RegisterCustomer(c, p, customersEvents);
    }

    @Bean
    CustomerDirectoryUseCase customerDirectory(JdbcCustomerRepository c, JdbcPlanRepository p, JdbcStationRepository s,
                                               EventPublisher customersEvents) {
        return new CustomerDirectory(c, p, s, customersEvents);
    }

    /** RN-CUS-06: plano de la sede en disco (FUMIGA_STORAGE_DIR). */
    @Bean
    FloorPlans floorPlans(JdbcCustomerRepository c, JdbcTemplate jdbc, @Value("${fumiga.storage.dir:./data/files}") String storageDir) {
        return new FloorPlans(c, new LocalFloorPlanStore(jdbc, Path.of(storageDir)));
    }

    @Bean
    StationsUseCase manageStations(JdbcStationRepository s, JdbcCustomerRepository c, EventPublisher customersEvents) {
        return new ManageStations(s, c, customersEvents);
    }
}
