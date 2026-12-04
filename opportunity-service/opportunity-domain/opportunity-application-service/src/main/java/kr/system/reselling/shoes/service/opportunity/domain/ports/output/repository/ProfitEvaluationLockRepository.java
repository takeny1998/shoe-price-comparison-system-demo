package kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;

public interface ProfitEvaluationLockRepository {

    void acquire(@NonNull ArticleVariant articleVariant);
}
