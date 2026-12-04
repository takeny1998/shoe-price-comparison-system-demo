package kr.system.reselling.shoes.service.catalog.application.security;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.service.catalog.application.*;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.*;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.RegisterCommand.Variant;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.BindingDecisionResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        CatalogRestController.class,
        ResolutionRestController.class
})
@ContextConfiguration(classes = {
        CatalogRestController.class,
        ResolutionRestController.class,
        CatalogSecurityConfiguration.class
})
class ArticleSizeSecurityConfigurationTest {

    private static final UUID RESOLUTION_ID = UUID.randomUUID();
    private static final UUID CATALOG_BINDING_ID = UUID.randomUUID();
    private static final UUID CATALOG_ENTRY_ID = UUID.randomUUID();
    private static final UUID TARGET_CATALOG_ENTRY_ID = UUID.randomUUID();
    private static final String VALID_MIXED_REQUEST = """
            {
              "_metadata": {
                "timestamp": "2026-09-17T06:20:00Z",
                "urls": ["https://www.nike.com/kr/"],
                "basis": {"binding": "official productCode"}
              },
              "entries": [
                {
                  "request": {
                    "variant": "ARTICLE",
                    "brandCode": "NIKE",
                    "bindings": ["A-1"]
                  }
                },
                {
                  "request": {
                    "variant": "SIZE",
                    "bindings": ["270"]
                  }
                }
              ]
            }
            """;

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
    void adminCanDecideBindingAndImport() throws Exception {
        doReturn(new BindingDecisionResult(List.of()))
                .when(catalogApplicationService).decideBinding(any());
        final TransferBindingsCommand transferCommand = new TransferBindingsCommand(
                CATALOG_ENTRY_ID,
                TARGET_CATALOG_ENTRY_ID);
        doReturn(new CatalogBindingTransferResult(List.of()))
                .when(catalogApplicationService).transferBindings(transferCommand);
        final RegisterCommand registerCommand = new RegisterCommand(
                Variant.ARTICLE, BrandCode.NIKE, List.of("A-1"));
        doReturn(new RegisterResult(
                CATALOG_ENTRY_ID,
                List.of(),
                List.of()))
                .when(catalogApplicationService).registerEntry(any(RegisterCommand.class));

        mockMvc.perform(patch(
                        "/resolutions/{resolutionId}/bindings/{catalogBindingId}",
                        RESOLUTION_ID,
                        CATALOG_BINDING_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"UNRESOLVED\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch(
                        "/catalog-entries/{catalogEntryId}/bindings",
                        CATALOG_ENTRY_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"catalogEntryId\":\"" + TARGET_CATALOG_ENTRY_ID + "\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/catalog-entries")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_MIXED_REQUEST))
                .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedCatalogRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/resolution-groups")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/resolutions")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/catalog-entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_MIXED_REQUEST))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(patch(
                        "/catalog-entries/{catalogEntryId}/bindings",
                        CATALOG_ENTRY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"catalogEntryId\":\"" + TARGET_CATALOG_ENTRY_ID + "\"}"))
                .andExpect(status().isUnauthorized());
    }
}
