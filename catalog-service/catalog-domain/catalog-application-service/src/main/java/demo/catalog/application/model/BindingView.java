package demo.catalog.application.model;

import java.util.UUID;

public record BindingView(UUID entryId, UUID bindingId, String text) {}
