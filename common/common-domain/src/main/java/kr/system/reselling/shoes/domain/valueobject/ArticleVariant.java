package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

import java.util.UUID;

public record ArticleVariant(@NonNull UUID articleId, @NonNull UUID sizeId) { }
