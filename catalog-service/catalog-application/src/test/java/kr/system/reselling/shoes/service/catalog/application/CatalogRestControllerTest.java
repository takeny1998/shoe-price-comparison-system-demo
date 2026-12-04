package kr.system.reselling.shoes.service.catalog.application;

import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService;
import kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.metadata.ArticleBindingMetadata;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import kr.system.reselling.shoes.service.catalog.application.security.CatalogSecurityConfiguration;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CatalogRestController.class)
@ContextConfiguration(classes = {
        CatalogRestController.class,
        CatalogSecurityConfiguration.class
})
class CatalogRestControllerTest {

    private static final UUID CATALOG_BINDING_ID = UUID.fromString(
            "22222222-2222-2222-2222-222222222222");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CatalogApplicationService catalogApplicationService;

    @MockitoBean
    private CatalogRestDataMapper catalogRestDataMapper;

    @MockitoBean
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void metadataRepresentationFindsMultipleBindingsByTheirIdentities() throws Exception {
        final UUID secondBindingId = UUID.fromString(
                "33333333-3333-3333-3333-333333333333");
        final String mediaType = CatalogRestController.METADATA_MEDIA_TYPE;
        when(catalogApplicationService.findAllBindingMetadata(
                Set.of(CATALOG_BINDING_ID, secondBindingId)))
                .thenReturn(List.of(
                        metadata(CATALOG_BINDING_ID, "Nike Air"),
                        metadata(secondBindingId, "Nike Dunk")));

        mockMvc.perform(get("/catalog-bindings")
                        .param("ids", CATALOG_BINDING_ID.toString(), secondBindingId.toString())
                        .accept(MediaType.valueOf(mediaType)))
                .andExpect(status().isOk())
                .andExpect(header().string("Vary", "Accept"))
                .andExpect(jsonPath("$[0].catalogBindingId")
                        .value(CATALOG_BINDING_ID.toString()))
                .andExpect(jsonPath("$[0].displayName").value("Nike Air"))
                .andExpect(jsonPath("$[1].catalogBindingId")
                        .value(secondBindingId.toString()))
                .andExpect(jsonPath("$[1].displayName").value("Nike Dunk"));

        verify(catalogApplicationService).findAllBindingMetadata(
                Set.of(CATALOG_BINDING_ID, secondBindingId));
        verifyNoInteractions(catalogRestDataMapper);
    }

    private static ArticleBindingMetadata metadata(
            final UUID bindingId,
            final String displayName) {
        return ArticleBindingMetadata.builder()
                .catalogBindingId(bindingId)
                .displayName(displayName)
                .thumbnailUrl("https://example.com/image.jpg")
                .detailUrl("https://example.com/article")
                .priceAmount(BigDecimal.valueOf(139000))
                .priceCurrency("KRW")
                .observedAt(Instant.parse("2026-09-17T06:20:00Z"))
                .build();
    }
}
