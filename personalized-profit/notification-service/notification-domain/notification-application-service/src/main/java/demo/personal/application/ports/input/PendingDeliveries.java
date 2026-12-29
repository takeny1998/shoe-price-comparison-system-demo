package demo.personal.application.ports.input;

import demo.personal.domain.QuoteRequest.Key;
import java.util.List;

public interface PendingDeliveries {
    List<Key> deliverPending();
}
