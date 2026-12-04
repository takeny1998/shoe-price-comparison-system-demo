package demo.shoes.product.application.port;

/** Synthetic quotations are provided as fixture values, never derived from operating pricing rules. */
public interface SyntheticQuoteInput {
    record Request(String publicationId, String recipientId) {}
    enum Status { AVAILABLE, FAILED }
    record Result(Status status, long difference) {}
    Result request(Request request);
}
