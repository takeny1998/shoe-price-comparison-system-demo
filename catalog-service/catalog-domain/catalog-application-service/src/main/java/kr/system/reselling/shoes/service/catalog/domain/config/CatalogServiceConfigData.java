package kr.system.reselling.shoes.service.catalog.domain.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Data
@Configuration
@Validated
@ConfigurationProperties(prefix = "catalog-service")
public class CatalogServiceConfigData {

    @NotBlank
    private String resolutionCreatedTopicName;

    @NotBlank
    private String productReintegrationRequestTopicName;

    @NotBlank
    private String resolutionCreatedConsumerGroupId;
}
