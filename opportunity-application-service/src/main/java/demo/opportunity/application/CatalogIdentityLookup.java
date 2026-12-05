package demo.opportunity.application;

import demo.opportunity.domain.MarketBook.ListingIdentity;

import java.util.Optional;

@FunctionalInterface
public interface CatalogIdentityLookup {
    Optional<ListingIdentity> find(String listing);
}
