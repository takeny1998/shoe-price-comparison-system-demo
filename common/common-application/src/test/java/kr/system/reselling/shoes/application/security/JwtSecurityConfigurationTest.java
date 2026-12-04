package kr.system.reselling.shoes.application.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtSecurityConfigurationTest {

    @Test
    void convertsRolesAndScopesTogether() {
        final Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("member-id")
                .claim("scope", "api")
                .claim(JwtSecurityConfiguration.ROLES_CLAIM, List.of("ADMIN"))
                .build();

        final var authentication = new JwtSecurityConfiguration()
                .jwtAuthenticationConverter()
                .convert(jwt);

        assertNotNull(authentication);
        final Set<String> authorities = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .collect(Collectors.toSet());
        assertTrue(authorities.containsAll(Set.of("SCOPE_api", "ROLE_ADMIN")));
    }

}
