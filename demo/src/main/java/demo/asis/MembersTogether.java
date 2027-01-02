package demo.asis;

import demo.notification.application.outbox.scheduler.QuoteRequestOutboxScheduler.Evaluation;
import demo.notification.application.ports.input.service.NotificationApplicationService;
import demo.notification.application.ports.output.repository.MemberRepository;
import demo.notification.application.ports.output.repository.MemberRepository.PendingQuote;
import demo.notification.application.ports.output.repository.QuoteRequestOutboxRepository;
import demo.notification.domain.NotificationDomainService;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.valueobject.PurchaseOffer;

import org.springframework.beans.factory.BeanFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

/** 알림 받을 회원 전체를 한 트랜잭션에 묶는다. */
public final class MembersTogether {
    private final BeanFactory beans;

    private final TransactionTemplate transaction;

    private List<PendingQuote> read = List.of();

    public MembersTogether(final BeanFactory beans) {
        this.beans = beans;
        transaction = new TransactionTemplate(beans.getBean(PlatformTransactionManager.class));
    }

    /** 계산할 회원의 설정을 한꺼번에 읽는다. */
    public int read() {
        final MemberRepository members = beans.getBean(MemberRepository.class);
        read = transaction.execute(status -> beans.getBean(QuoteRequestOutboxRepository.class).pending().stream()
                .flatMap(request -> members.findForPendingQuote(request.key()).stream())
                .toList());
        return read.size();
    }

    /** 읽어 둔 설정으로 계산한다. 지금 구조와 비교하려고 계산만 하고 저장하지 않는다. */
    public List<Evaluation> evaluate(final PurchaseOffer offer) {
        return read.stream().map(pending -> evaluate(pending, offer)).toList();
    }

    private Evaluation evaluate(final PendingQuote pending, final PurchaseOffer offer) {
        final QuoteRequest.Basis basis = pending.request().pricedAt(offer);
        return Evaluation.builder()
                .request(pending.request())
                .notification(beans.getBean(NotificationDomainService.class)
                        .evaluate(basis, basis.calculate(), pending.current()).notification())
                .build();
    }

    /** 계산한 결과를 한 트랜잭션에 저장한다. 한 회원이 실패하면 모두 롤백된다. */
    public void save(final PurchaseOffer offer) {
        final NotificationApplicationService notifications = beans.getBean(NotificationApplicationService.class);
        transaction.executeWithoutResult(status -> beans.getBean(QuoteRequestOutboxRepository.class).pending()
                .forEach(request -> notifications.evaluateCurrent(request.key(), offer)));
    }
}
