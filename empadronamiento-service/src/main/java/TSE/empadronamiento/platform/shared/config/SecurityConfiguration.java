package TSE.empadronamiento.platform.shared.config;

import TSE.empadronamiento.platform.shared.trace.TraceContext;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.nio.charset.StandardCharsets;

/**
 * Autorización propia del servicio: una petición puede llegar sin pasar por el Gateway.
 * <ul>
 *   <li>{@code /internal/**}: solo credenciales de servicio.</li>
 *   <li>Rutas públicas: las que cada servicio declara en {@code security.public-*}.</li>
 *   <li>Todo lo demás: solo roles de usuario; una credencial de servicio recibe 403.</li>
 * </ul>
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final String[] publicPaths;
    private final String[] publicGetPaths;

    public SecurityConfiguration(JwtAuthenticationFilter jwtAuthenticationFilter,
                                 @Value("${security.public-paths:}") String[] publicPaths,
                                 @Value("${security.public-get-paths:}") String[] publicGetPaths) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.publicPaths = publicPaths;
        this.publicGetPaths = publicGetPaths;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers("/internal/**").hasRole("SERVICE")
                            .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
                                    "/v3/api-docs.yaml", "/actuator/health/**", "/error").permitAll()
                            .requestMatchers("/actuator/**").hasRole("ADMIN");
                    if (publicPaths.length > 0) {
                        auth.requestMatchers(publicPaths).permitAll();
                    }
                    if (publicGetPaths.length > 0) {
                        auth.requestMatchers(HttpMethod.GET, publicGetPaths).permitAll();
                    }
                    auth.anyRequest().hasAnyRole("ADMIN", "REVIEWER", "CITIZEN");
                })
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) ->
                                writeProblem(response, HttpServletResponse.SC_UNAUTHORIZED,
                                        "Authentication required",
                                        "A valid Bearer token is required to access this resource"))
                        .accessDeniedHandler((request, response, exception) ->
                                writeProblem(response, HttpServletResponse.SC_FORBIDDEN,
                                        "Access denied",
                                        "The authenticated account does not have permission for this resource"))
                )
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(basic -> basic.disable())
                .formLogin(form -> form.disable())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** El filtro solo debe correr dentro de la cadena de seguridad, no otra vez como filtro del contenedor. */
    @Bean
    FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterOnlyInSecurityChain(JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    private static void writeProblem(HttpServletResponse response, int status, String title, String detail)
            throws java.io.IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String body = "{\"type\":\"urn:tse:problem:" + status + "\",\"title\":\"" + title
                + "\",\"status\":" + status + ",\"detail\":\"" + detail
                + "\",\"traceId\":\"" + TraceContext.currentOrNew() + "\"}";
        response.getWriter().write(body);
    }
}
