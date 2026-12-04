package kr.system.reselling.shoes.service.integration.domain.exception;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.exception.DomainException;
import kr.system.reselling.shoes.service.integration.domain.entity.IntegrationLine;

public class IntegrationDomainException extends DomainException {

    public IntegrationDomainException(@NonNull String message) {
        super(message);
    }

    public IntegrationDomainException(@NonNull String message, @NonNull Throwable cause) {
        super(message, cause);
    }

    public static @NonNull String missingPriceMessage(final @NonNull IntegrationLine line) {
        return "판매가 혹은 구매가 둘 중 하나는 가지고 있어야 합니다. articleId=%s, sizeId=%s"
                .formatted(
                        line.getArticleVariant().articleId(),
                        line.getArticleVariant().sizeId());
    }

    public static @NonNull String nonPositivePriceMessage(final @NonNull IntegrationLine line) {
        return "판매가와 구매가는 0보다 커야 합니다. articleId=%s, sizeId=%s"
                .formatted(
                        line.getArticleVariant().articleId(),
                        line.getArticleVariant().sizeId());
    }
}
