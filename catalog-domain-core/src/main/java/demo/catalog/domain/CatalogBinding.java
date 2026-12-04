package demo.catalog.domain;

/** 하나의 외부 목록이 가리키는 정규 상품·사이즈와 연결 세대. */
public record CatalogBinding(String variant, long generation) {
    public static CatalogBinding bind(CatalogBinding existing, String variant) {
        if (existing == null) {
            return new CatalogBinding(variant, 1);
        }
        if (!existing.variant.equals(variant)) {
            throw new IllegalStateException("이미 다른 정규 상품에 연결된 목록입니다.");
        }
        return existing;
    }

    public CatalogBinding rebind(String variant) {
        return this.variant.equals(variant) ? this : new CatalogBinding(variant, generation + 1);
    }
}
