package kr.system.reselling.shoes.service.product.application.security;

import kr.system.reselling.shoes.service.product.application.CouponGroupRestController;
import kr.system.reselling.shoes.service.product.application.DiscordInteractionRestController;
import kr.system.reselling.shoes.service.product.application.DiscordInteractionVerifier;
import kr.system.reselling.shoes.service.product.application.PaymentMethodRestController;
import kr.system.reselling.shoes.service.product.application.ProductDiscordProfitRenderer;
import kr.system.reselling.shoes.service.product.application.ProductRestController;
import kr.system.reselling.shoes.service.product.application.PromotionRestController;
import kr.system.reselling.shoes.service.product.application.exception.handler.ProductExceptionHandler;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.ProductApplicationService;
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
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        ProductRestController.class,
        DiscordInteractionRestController.class,
        PaymentMethodRestController.class,
        PromotionRestController.class,
        CouponGroupRestController.class
})
@ContextConfiguration(classes = {
        ProductRestController.class,
        DiscordInteractionRestController.class,
        PaymentMethodRestController.class,
        PromotionRestController.class,
        CouponGroupRestController.class,
        ProductSecurityConfiguration.class,
        ProductExceptionHandler.class
})
class ProductSecurityConfigurationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductApplicationService productApplicationService;

    @MockitoBean
    private MarketApplicationService marketApplicationService;

    @MockitoBean
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private DiscordInteractionVerifier discordInteractionVerifier;

    @MockitoBean
    private ProductDiscordProfitRenderer productDiscordProfitRenderer;

    @Test
    void productRoutesStillRequireAdminRole() throws Exception {
        final UUID productId = UUID.randomUUID();
        mockMvc.perform(get("/products/{productId}", productId))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/products/{productId}", productId)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void promotionsAndCouponGroupsRequireAdminRole() throws Exception {
        when(marketApplicationService.findPromotions("MUSINSA")).thenReturn(List.of());
        when(marketApplicationService.findCouponGroups("MUSINSA")).thenReturn(List.of());
        mockMvc.perform(get("/markets/promotions").param("marketCode", "MUSINSA"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/markets/promotions").param("marketCode", "MUSINSA")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/markets/promotions").param("marketCode", "MUSINSA")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/markets/coupon-groups").param("marketCode", "MUSINSA"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/markets/coupon-groups").param("marketCode", "MUSINSA")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/markets/coupon-groups").param("marketCode", "MUSINSA")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/markets/promotions").contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/markets/coupon-groups").contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        final UUID groupId = UUID.randomUUID();
        mockMvc.perform(put("/markets/coupon-groups/{couponGroupId}", groupId)
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/markets/coupon-groups/{couponGroupId}", groupId)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void gradesAndPaymentMethodsRemainAvailableToAuthenticatedMembers() throws Exception {
        when(marketApplicationService.findGrades("MUSINSA")).thenReturn(List.of(1, 2));
        when(marketApplicationService.findPaymentMethods("MUSINSA")).thenReturn(List.of());
        mockMvc.perform(get("/markets/grades").param("marketCode", "MUSINSA"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/markets/grades").param("marketCode", "MUSINSA")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
        mockMvc.perform(get("/markets/payment-methods").param("marketCode", "MUSINSA"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/markets/payment-methods").param("marketCode", "MUSINSA")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isOk());
    }
}
