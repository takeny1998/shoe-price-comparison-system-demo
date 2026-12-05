package demo.product.application.ports.output.repository;

import demo.common.domain.valueobject.BindingText;
import demo.product.application.model.ApprovalResult;
import demo.product.application.model.QuoteResult;
import demo.product.application.ports.output.message.ProductOutbox.StartIntegration;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductCommitPort {
    void commitObservation(UUID eventId, Product product, Observation observation, BindingText binding,
                           Optional<StartIntegration> obligation);
    void commitInterpretations(UUID eventId, List<Observation> observations, List<StartIntegration> obligations);
    void commitApproval(IntegrationApproval approval, ApprovalResult response);
    void commitQuote(QuoteResult quote);
}
