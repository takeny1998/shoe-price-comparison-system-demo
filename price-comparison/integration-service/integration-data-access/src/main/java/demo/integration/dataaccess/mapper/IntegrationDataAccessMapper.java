package demo.integration.dataaccess.mapper;

import demo.integration.dataaccess.entity.IntegrationEntity;
import demo.integration.dataaccess.entity.IntegrationLineEntity;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.entity.IntegrationLine;

public final class IntegrationDataAccessMapper {
    public IntegrationEntity toEntity(final Integration integration) {
        final IntegrationLine line = integration.line();
        final IntegrationLineEntity lineEntity = IntegrationLineEntity.builder()
                .id(line.lineId())
                .productId(line.productId())
                .entryId(line.entryId())
                .sellingPrice(line.sellingPrice())
                .buyingPrice(line.buyingPrice())
                .build();
        return IntegrationEntity.builder()
                .id(integration.integrationId())
                .productId(integration.productId())
                .observationId(integration.observationId())
                .revision(integration.revision())
                .marketCode(integration.marketCode())
                .tradeType(integration.tradeType())
                .line(lineEntity)
                .observedAt(integration.observedAt())
                .validUntil(integration.validUntil())
                .createdAt(integration.createdAt())
                .status(integration.status())
                .failures(integration.failures())
                .build();
    }

    public Integration toDomain(final IntegrationEntity entity) {
        final IntegrationLineEntity line = entity.line();
        final IntegrationLine restored = IntegrationLine.builder()
                .id(line.id())
                .productId(line.productId())
                .entryId(line.entryId())
                .sellingPrice(line.sellingPrice())
                .buyingPrice(line.buyingPrice())
                .build();
        return Integration.builder()
                .id(entity.id())
                .productId(entity.productId())
                .observationId(entity.observationId())
                .revision(entity.revision())
                .marketCode(entity.marketCode())
                .tradeType(entity.tradeType())
                .line(restored)
                .observedAt(entity.observedAt())
                .validUntil(entity.validUntil())
                .createdAt(entity.createdAt())
                .status(entity.status())
                .failures(entity.failures())
                .build();
    }
}
