package co.fumigaplagas;

import co.fumigaplagas.platform.security.JwtAuthenticationFilter;
import co.fumigaplagas.platform.web.ErrorEnvelope;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/** RNF-03: API sin estado con JWT (emitido por iam-service). Todas las rutas de customers son de ADMIN. */
@Configuration
public class SecurityConfig {

    private static final String[] ADMIN_ROUTES = {
            "/api/v1/customers/**", "/api/v1/plans", "/api/v1/sites/**", "/api/v1/stations/**"};

    @Bean
    SecurityFilterChain api(HttpSecurity http, @Value("${fumiga.jwt.secret}") String secret, ObjectMapper json)
            throws Exception {
        http.csrf(c -> c.disable())
                .cors(Customizer.withDefaults())
                .httpBasic(b -> b.disable())
                .formLogin(f -> f.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new JwtAuthenticationFilter(secret), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // /error publico: si no, cualquier 500 se disfraza de 401
                        .requestMatchers("/actuator/health", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/customers/mine").hasRole("CUSTOMER")
                        // ADR-005: documents-service lee el cliente (NIT, plan) para emitir el certificado
                        .requestMatchers(HttpMethod.GET, "/api/v1/customers/*").hasAnyRole("ADMIN", "SERVICE")
                        .requestMatchers(ADMIN_ROUTES).hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) ->
                                write(res, json, 401, ErrorEnvelope.of("AUTH_REQUIRED", "Inicia sesion para continuar")))
                        .accessDeniedHandler((req, res, ex) ->
                                write(res, json, 403, ErrorEnvelope.of("FORBIDDEN", "No tienes permiso para esta accion"))));
        return http.build();
    }

    private static void write(HttpServletResponse res, ObjectMapper json, int status, ErrorEnvelope body) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        json.writeValue(res.getOutputStream(), body);
    }
}
