package kr.system.reselling.shoes.service.product.application.security;

import org.jspecify.annotations.NonNull;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class ProductSecurityConfiguration {

    @Bean
    @Profile("!local")
    public SecurityFilterChain productSecurityFilterChain(
            final @NonNull HttpSecurity http,
            final @NonNull JwtAuthenticationConverter jwtAuthenticationConverter
    ){
        http.csrf(AbstractHttpConfigurer::disable);
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        http.authorizeHttpRequests(authorize -> authorize
                .requestMatchers(
                        HttpMethod.GET,
                        "/actuator/health",
                        "/actuator/health/liveness",
                        "/actuator/health/readiness"
                )
                .permitAll()
                .requestMatchers(HttpMethod.POST, "/discord/interactions")
                .permitAll()
                .requestMatchers("/products/**")
                .hasRole("ADMIN")
                .requestMatchers("/markets/promotions/**")
                .hasRole("ADMIN")
                .requestMatchers("/markets/coupon-groups/**")
                .hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/markets/payment-methods")
                .authenticated()
                .requestMatchers(HttpMethod.GET, "/markets/grades")
                .authenticated()
                .anyRequest().denyAll());
        http.oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)));
        return http.build();
    }

    @Bean
    @Profile("local")
    public SecurityFilterChain productLocalSecurityFilterChain(
            final @NonNull HttpSecurity http,
            final @NonNull JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable);
        http.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
        http.authorizeHttpRequests(authorize -> authorize
                .requestMatchers(
                        HttpMethod.GET,
                        "/actuator/health",
                        "/actuator/health/liveness",
                        "/actuator/health/readiness"
                )
                .permitAll()
                .anyRequest().permitAll());
        http.oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)));
        return http.build();
    }
}
