package kr.system.reselling.shoes.service.catalog.application;

import io.swagger.v3.oas.annotations.media.Schema;

public record CatalogEntryRegistrationResponse(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        int registered,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        int noOp,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
        int failed
) {
}
