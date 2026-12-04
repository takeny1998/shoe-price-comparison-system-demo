package kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Opportunity;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.OpportunityId;

import java.util.List;

public interface OpportunityRepository {

    List<ArticleVariant> findAllActiveVariantsByMarket(@NonNull ProductMarketId marketId);

    List<Opportunity> findAllByMarket(@NonNull ProductMarketId marketId);

    List<Opportunity> findAllByArticleVariants(@NonNull List<ArticleVariant> variants);

    List<Opportunity> findAllByIds(@NonNull List<OpportunityId> opportunityIds);

    void saveAll(@NonNull List<Opportunity> opportunities);
}
