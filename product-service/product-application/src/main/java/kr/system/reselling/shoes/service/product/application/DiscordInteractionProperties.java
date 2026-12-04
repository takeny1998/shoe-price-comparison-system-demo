package kr.system.reselling.shoes.service.product.application;

import org.jspecify.annotations.NonNull;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "product-service.discord")
public record DiscordInteractionProperties(
        @NotBlank @NonNull String applicationId,
        @NotBlank @NonNull String botUserId,
        @NotBlank @NonNull String publicKey) { }
