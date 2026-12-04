package demo.shoes.product.application.port;

public interface SyntheticQuoteProvider {
    SyntheticQuoteInput.Result quote(SyntheticQuoteInput.Request request);
}
