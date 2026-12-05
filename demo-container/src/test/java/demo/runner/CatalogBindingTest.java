package demo.runner;

import demo.catalog.application.mapper.CatalogApplicationMapper;
import demo.catalog.application.ports.output.message.CatalogOutbox.Destination;
import demo.catalog.application.service.CatalogApplicationServiceImpl;
import demo.catalog.dataaccess.adapter.MemoryCatalogRepository;
import demo.catalog.dataaccess.mapper.CatalogDataAccessMapper;
import demo.catalog.domain.service.CatalogDomainServiceImpl;
import demo.catalog.messaging.inbound.CatalogInbound;
import demo.catalog.messaging.mapper.CatalogMessagingMapper;
import demo.catalog.messaging.mapper.CatalogMessagingMapper.Changed;
import demo.catalog.messaging.mapper.CatalogMessagingMapper.Register;
import demo.catalog.messaging.mapper.CatalogMessagingMapper.Transfer;
import demo.catalog.messaging.outbound.CatalogOutbound;
import demo.common.domain.valueobject.CatalogEntryId;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CatalogBindingTest {
    @Test
    void keepsTheChildIdentityAcrossExplicitTransferAndReplays() {
        var mapper = new CatalogMessagingMapper();
        var repository = new MemoryCatalogRepository(new CatalogDataAccessMapper());
        var service = new CatalogApplicationServiceImpl(repository, repository, repository,
                new CatalogDomainServiceImpl(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)), new CatalogApplicationMapper());
        var inbound = new CatalogInbound(service, mapper);
        var outbound = new CatalogOutbound(repository, mapper);
        var product = new ArrayList<Changed>();
        var opportunity = new ArrayList<Changed>();

        var first = inbound.register(new Register(UUID.randomUUID(), null, "k"));
        var other = inbound.register(new Register(UUID.randomUUID(), null, "other"));
        assertEquals(first, inbound.register(new Register(UUID.randomUUID(), first.entryId(), "K")));
        assertThrows(IllegalStateException.class,
                () -> inbound.register(new Register(UUID.randomUUID(), other.entryId(), "k")));
        assertEquals(first, service.resolve("k").orElseThrow());
        assertEquals(1, repository.findById(new CatalogEntryId(first.entryId())).orElseThrow().bindings().size());
        assertEquals(1, repository.findById(new CatalogEntryId(other.entryId())).orElseThrow().bindings().size());
        assertTrue(outbound.publishNext(Destination.PRODUCT, product::add));
        assertTrue(outbound.publishNext(Destination.PRODUCT, product::add));
        assertFalse(outbound.publishNext(Destination.PRODUCT, product::add));
        assertFalse(outbound.publishNext(Destination.OPPORTUNITY, opportunity::add));

        var transfer = new Transfer(UUID.randomUUID(), first.entryId(), other.entryId(), first.bindingId(), "k");
        var moved = inbound.transfer(transfer);
        assertEquals(other.entryId(), moved.entryId());
        assertEquals(first.bindingId(), moved.bindingId());
        assertEquals(moved, service.resolve("K").orElseThrow());
        assertTrue(repository.findById(new CatalogEntryId(first.entryId())).orElseThrow().bindings().isEmpty());
        var children = repository.findById(new CatalogEntryId(other.entryId())).orElseThrow().bindings();
        assertEquals(2, children.size());
        assertEquals(1, children.stream().filter(child -> child.id().value().equals(first.bindingId())).count());
        assertEquals(moved, inbound.transfer(transfer));

        assertTrue(service.hasPendingTransfer("k"));
        assertThrows(IllegalStateException.class, () -> outbound.publishNext(Destination.PRODUCT, message -> {
            throw new IllegalStateException("합성 수신 실패");
        }));
        assertTrue(outbound.publishNext(Destination.PRODUCT, product::add));
        assertTrue(service.hasPendingTransfer("K"));
        assertTrue(outbound.publishNext(Destination.OPPORTUNITY, opportunity::add));
        assertFalse(service.hasPendingTransfer("k"));
        assertEquals(3, product.size());
        assertEquals(product.getLast(), opportunity.getFirst());
        assertFalse(outbound.publishNext(Destination.PRODUCT, product::add));
        assertFalse(outbound.publishNext(Destination.OPPORTUNITY, opportunity::add));
    }
}
