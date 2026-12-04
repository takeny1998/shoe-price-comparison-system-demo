package demo.shoes.product.application;

import demo.shoes.product.application.port.SyntheticQuoteInput;
import demo.shoes.product.application.port.SyntheticQuoteProvider;

public final class SyntheticQuoteService implements SyntheticQuoteInput {
    private final SyntheticQuoteProvider provider;

    public SyntheticQuoteService(SyntheticQuoteProvider provider) {
        this.provider = provider;
    }

    @Override
    public Result request(Request request) {
        return provider.quote(request);
    }
}
