package kr.system.reselling.shoes.service.integration.domain.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@Data
@Configuration
@Validated
@ConfigurationProperties(prefix = "integration-service")
public class IntegrationServiceConfigData {
    @NotBlank
    private String productApprovalRequestTopicName;
    @NotBlank
    private String productApprovalResponseTopicName;
    @NotBlank
    private String contributionRequestTopicName;
    @NotBlank
    private String contributionResponseTopicName;
    @NotBlank
    private String profitReleaseRequestTopicName;

    @NotBlank
    private String integrationRequestTopicName;
}
