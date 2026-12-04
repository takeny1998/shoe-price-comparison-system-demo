package kr.system.reselling.shoes.service.catalog.application;

import kr.system.reselling.shoes.service.catalog.application.exception.handler.CatalogExceptionHandler;
import kr.system.reselling.shoes.service.catalog.application.security.CatalogSecurityConfiguration;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.BindingDecisionResult;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ResolutionRestController.class)
@ContextConfiguration(classes = {
        ResolutionRestController.class,
        CatalogSecurityConfiguration.class,
        CatalogExceptionHandler.class
})
class ResolutionRestControllerTest {

    private static final UUID BINDING_ID = UUID.fromString(
            "55555555-5555-5555-5555-555555555555");
    private static final UUID RESOLUTION_ID = UUID.fromString(
            "66666666-6666-6666-6666-666666666666");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CatalogApplicationService catalogApplicationService;


    @MockitoBean
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void decideResolutionBinding200() throws Exception {
        doReturn(new BindingDecisionResult(List.of(RESOLUTION_ID)))
                .when(catalogApplicationService).decideBinding(any());

        mockMvc.perform(patch(
                        "/resolutions/{resolutionId}/bindings/{catalogBindingId}",
                        RESOLUTION_ID,
                        BINDING_ID)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"UNRESOLVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.changedResolutionIds[0]")
                        .value(RESOLUTION_ID.toString()));

        mockMvc.perform(patch(
                        "/resolutions/{resolutionId}/bindings/{catalogBindingId}",
                        RESOLUTION_ID,
                        BINDING_ID)
                        .with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PENDING\"}"))
                .andExpect(status().isBadRequest());

        final ArgumentCaptor<CatalogApplicationService.BindingDecisionCommand> commandCaptor =
                ArgumentCaptor.forClass(CatalogApplicationService.BindingDecisionCommand.class);
        verify(catalogApplicationService).decideBinding(commandCaptor.capture());
        assertThat(commandCaptor.getValue()).isEqualTo(
                new CatalogApplicationService.BindingDecisionCommand(
                        RESOLUTION_ID, BINDING_ID, ResolutionStatus.UNRESOLVED));
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }
}
