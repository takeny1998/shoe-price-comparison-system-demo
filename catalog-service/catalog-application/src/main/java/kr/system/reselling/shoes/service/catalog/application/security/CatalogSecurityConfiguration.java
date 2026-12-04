package kr.system.reselling.shoes.service.catalog.application.security;

import org.jspecify.annotations.NonNull;

import jakarta.servlet.http.HttpServletRequest;
import kr.system.reselling.shoes.service.catalog.application.CatalogRestController;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
public class CatalogSecurityConfiguration {

    private static final RequestMatcher CATALOG_BINDING_METADATA_REQUEST =
            CatalogSecurityConfiguration::isCatalogBindingMetadataRequest;

    private static boolean isCatalogBindingMetadataRequest(
            final @NonNull HttpServletRequest request) {
        if (!HttpMethod.GET.matches(request.getMethod())
                || !CatalogRestController.METADATA_MEDIA_TYPE.equals(
                        request.getHeader(HttpHeaders.ACCEPT))) {
            return false;
        }
        final String path = request.getRequestURI()
                .substring(request.getContextPath().length());
        return "/catalog-bindings".equals(path)
                || (path.startsWith("/catalog-bindings/")
                && path.substring("/catalog-bindings/".length()).indexOf('/') < 0);
    }

    @Bean
    @Profile("!local")
    public SecurityFilterChain catalogSecurityFilterChain(
            final @NonNull HttpSecurity http,
            final @NonNull JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable);
        http.sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        http.authorizeHttpRequests(authorize -> authorize
                .requestMatchers(
                        HttpMethod.GET,
                        "/actuator/health",
                        "/actuator/health/liveness",
                        "/actuator/health/readiness")
                .permitAll()
                .requestMatchers(CATALOG_BINDING_METADATA_REQUEST)
                .permitAll()
                .requestMatchers(
                        "/catalog-entries",
                        "/catalog-entries/**",
                        "/catalog-bindings",
                        "/catalog-bindings/**",
                        "/resolutions",
                        "/resolutions/**",
                        "/resolution-groups",
                        "/resolution-groups/**")
                .hasRole("ADMIN")
                .anyRequest().denyAll());
        http.oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)));
        return http.build();
    }

    @Bean
    @Profile("local")
    public SecurityFilterChain catalogLocalSecurityFilterChain(
            final @NonNull HttpSecurity http,
            final @NonNull JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable);
        http.sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        http.authorizeHttpRequests(authorize -> authorize
                .requestMatchers(
                        HttpMethod.GET,
                        "/actuator/health",
                        "/actuator/health/liveness",
                        "/actuator/health/readiness")
                .permitAll()
                .anyRequest().permitAll());
        http.oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)));
        return http.build();
    }
}
