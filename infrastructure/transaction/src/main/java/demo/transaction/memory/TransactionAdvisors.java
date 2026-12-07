package demo.transaction.memory;

import java.util.Set;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.BeanFactoryTransactionAttributeSourceAdvisor;
import org.springframework.transaction.interceptor.TransactionInterceptor;

public final class TransactionAdvisors {
    private TransactionAdvisors() {}

    public static BeanFactoryTransactionAttributeSourceAdvisor forTypes(
            final TransactionManager manager, final Class<?>... types) {
        final Set<Class<?>> targets = Set.of(types);
        final AnnotationTransactionAttributeSource attributes = new AnnotationTransactionAttributeSource();
        final TransactionInterceptor interceptor = new TransactionInterceptor(manager, attributes);
        final BeanFactoryTransactionAttributeSourceAdvisor advisor = new BeanFactoryTransactionAttributeSourceAdvisor();
        advisor.setClassFilter(targets::contains);
        advisor.setTransactionAttributeSource(attributes);
        advisor.setAdvice(interceptor);
        return advisor;
    }
}
