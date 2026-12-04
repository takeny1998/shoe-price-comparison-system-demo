package kr.system.reselling.shoes.service.product.application.security;

import kr.system.reselling.shoes.application.security.JwtSecurityConfiguration;
import kr.system.reselling.shoes.service.product.application.ProductRestController;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.ProductMetadataRepository;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.ObservationOptionMetadataRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        ProductRestController.class
})
@ContextConfiguration(classes = {
        ProductRestController.class,
        ProductSecurityConfiguration.class,
        JwtSecurityConfiguration.class
})
@ActiveProfiles("local")
class ProductLocalSecurityConfigurationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductApplicationService productApplicationService;

    @MockitoBean
    private ProductMetadataRepository productMetadataRepository;

    @MockitoBean
    private ObservationOptionMetadataRepository productOptionMetadataRepository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void localProfilePermitsUnauthenticatedProductRequest() throws Exception {
        mockMvc.perform(get("/products/{productId}", UUID.randomUUID()))
                .andExpect(status().isOk());
    }
}
