package demo.shoes.catalog.domain;

public record ListingBinding(Key key, Target target, long revision) {
    public record Key(String market, String listing, String variant) {}
    public record Target(String item, String variant) {}

    public static ListingBinding register(Key key, Target target) {
        return new ListingBinding(key, target, 1);
    }

    public ListingBinding linkTo(Target requested) {
        if (!target.equals(requested)) {
            throw new IllegalStateException("해당 시장 목록과 규격은 이미 다른 상품·규격에 연결돼 있습니다.");
        }
        return this;
    }

    public ListingBinding revise(long expectedRevision, Target requested) {
        if (revision != expectedRevision) {
            throw new IllegalStateException("요청한 매핑 리비전과 현재 리비전이 다릅니다.");
        }
        return target.equals(requested) ? this : new ListingBinding(key, requested, revision + 1);
    }
}
