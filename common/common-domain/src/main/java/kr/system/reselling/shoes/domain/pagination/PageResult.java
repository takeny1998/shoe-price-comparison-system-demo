package kr.system.reselling.shoes.domain.pagination;

import org.jspecify.annotations.NonNull;

import java.util.List;

public record PageResult<T>(
        @NonNull List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
