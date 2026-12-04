package kr.system.reselling.shoes.service.integration.domain;

import jakarta.validation.ConstraintViolationException;
import kr.system.reselling.shoes.service.integration.domain.mapper.IntegrationDataMapper;
import kr.system.reselling.shoes.service.integration.domain.ports.input.service.IntegrationApplicationService;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.IntegrationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class IntegrationApplicationServiceImplTest {
    private final IntegrationDataMapper mapper = mock(IntegrationDataMapper.class);
    private final IntegrationCreateHelper helper = mock(IntegrationCreateHelper.class);
    private final IntegrationRepository repository = mock(IntegrationRepository.class);
    private final IntegrationApplicationServiceImpl service =
            new IntegrationApplicationServiceImpl(mapper, helper, repository);

    @Test
    void rejectsNullCommandAtInputBoundary() {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(MethodValidationPostProcessor.class);
            context.registerBean(IntegrationApplicationServiceImpl.class, () -> service);
            context.refresh();
            final IntegrationApplicationService port = context.getBean(IntegrationApplicationService.class);
            assertThatThrownBy(() -> port.createIntegration(null))
                    .isInstanceOf(ConstraintViolationException.class);
            verifyNoInteractions(helper, mapper, repository);
        }
    }

}
