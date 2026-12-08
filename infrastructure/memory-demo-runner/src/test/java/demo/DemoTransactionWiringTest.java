package demo;

import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.aop.Advisor;
import org.springframework.aop.framework.Advised;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

final class DemoTransactionWiringTest {
    @Test
    void eachTransactionalBeanReceivesOnlyItsOwnContextManager() {
        final Map<String, List<String>> targets = Map.of(
                "catalogTransactionManager", List.of("catalogCatalog", "catalogOutbox"),
                "integrationTransactionManager", List.of(
                        "integrationApplication", "integrationApprovalSaga", "integrationContributionHelper",
                        "integrationContributionSaga", "integrationCreateHelper", "integrationListener",
                        "integrationSagaHelper", "integrationObservationHelper"),
                "memberTransactionManager", List.of(
                        "memberDeliveryHelper", "memberMembers", "memberSaga",
                        "memberNotificationProfitCalculationRequestHelper", "memberNotificationQueries",
                        "memberReceiptHelper", "memberCalculationHelper"),
                "opportunityTransactionManager", List.of(
                        "opportunityContribution", "opportunityContributionOutbox",
                        "opportunityProfitOutbox", "opportunityProfits"),
                "productTransactionManager", List.of(
                        "productIntegrationHelper", "productMemberHelper", "productProduct",
                        "productApprovalRequestHelper", "productProfitCalculationRequestHelper",
                        "productResolutionMessageListenerImpl"));

        try (DemoRuntime runtime = new DemoConfiguration().start(Clock.systemUTC(), delivery -> true, receipt -> {})) {
            final Map<String, TransactionManager> managers = runtime.context().getBeansOfType(TransactionManager.class);
            assertEquals(targets.keySet(), managers.keySet());

            targets.forEach((managerName, names) -> {
                for (final String name : names) {
                    final Advised proxy = assertInstanceOf(Advised.class, runtime.context().getBean(name), name);
                    final List<TransactionInterceptor> interceptors = Arrays.stream(proxy.getAdvisors())
                            .map(Advisor::getAdvice)
                            .filter(TransactionInterceptor.class::isInstance)
                            .map(TransactionInterceptor.class::cast)
                            .toList();
                    assertEquals(1, interceptors.size(), name);
                    assertSame(managers.get(managerName), interceptors.getFirst().getTransactionManager(), name);
                }
            });
        }
    }
}
