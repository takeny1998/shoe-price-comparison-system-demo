package demo.integration.domain;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ProductId;
import demo.integration.domain.entity.IntegrationLine;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

final class IntegrationLineIdentityTest {
    @Test
    void comparesRestoredAndNewLinesByTheirBusinessIds() {
        final ProductId product = new ProductId(UUID.randomUUID());
        final CatalogEntryId entry = new CatalogEntryId(UUID.randomUUID());
        final IntegrationLine.Draft draft = new IntegrationLine.Draft(product, entry, Optional.empty(),
                Optional.of(new Money(BigDecimal.TEN)));
        final IntegrationLine line = draft.initialize();
        final IntegrationLine restored = new IntegrationLine(line.id(), product, entry,
                Optional.empty(), Optional.of(new Money(BigDecimal.ONE)));

        assertEquals(line, restored);
        assertEquals(line.hashCode(), restored.hashCode());
        assertNotEquals(line, draft.initialize());
    }
}
