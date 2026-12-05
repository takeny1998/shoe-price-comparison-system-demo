package demo.opportunity.application.ports.output.repository;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.opportunity.application.ports.input.ProfitQueryHandler.ProfitView;
import demo.opportunity.application.ports.output.message.OpportunityOutbox.Candidate;
import demo.opportunity.domain.event.ContributionReleasedEvent;

import java.util.List;
import java.util.Set;

@FunctionalInterface
public interface PublicationCommitOutputPort {
    boolean commit(ContributionReleasedEvent released, Set<CatalogEntryId> entries,
                   List<ProfitView> publishedRows, List<Candidate> noticeRows);
}
