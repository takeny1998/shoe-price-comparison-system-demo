package kr.system.reselling.shoes.service.product.domain.config;

import org.jspecify.annotations.Nullable;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Data
@Configuration
@Validated
@ConfigurationProperties(prefix = "product-service")
public class ProductServiceConfigData {

    @NotBlank
    private @Nullable String productApprovalRequestTopicName;

    @NotBlank
    private @Nullable String productApprovalResponseTopicName;

    @NotBlank
    private @Nullable String integrationRequestTopicName;

    @NotBlank
    private @Nullable String productCreationRequestTopicName;

    @NotBlank
    private @Nullable String profitCalculationRequestTopicName;

    @NotBlank
    private @Nullable String profitCalculationResponseTopicName;

    @NotBlank
    private @Nullable String profitCalculationRequestConsumerGroupId;

    @NotBlank
    private @Nullable String resolutionCreatedTopicName;

    @NotBlank
    private @Nullable String productReintegrationRequestTopicName;

    @NotBlank
    private @Nullable String productReintegrationRequestConsumerGroupId;

}
