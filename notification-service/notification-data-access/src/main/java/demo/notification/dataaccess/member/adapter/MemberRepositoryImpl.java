package demo.notification.dataaccess.member.adapter;

import demo.notification.application.ports.output.repository.MemberRepository;
import demo.notification.dataaccess.member.entity.MemberEntity;
import demo.notification.dataaccess.member.mapper.MemberDataAccessMapper;
import demo.notification.dataaccess.member.repository.MemberJpaRepository;
import demo.notification.dataaccess.outbox.entity.QuoteRequestEntity;
import demo.notification.dataaccess.outbox.mapper.QuoteRequestDataAccessMapper;
import demo.notification.dataaccess.outbox.repository.QuoteRequestJpaRepository;
import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.QuoteRequest.Key;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Component
public final class MemberRepositoryImpl implements MemberRepository {
    private final MemberJpaRepository members;

    private final QuoteRequestJpaRepository requests;

    private final MemberDataAccessMapper memberMapper;

    private final QuoteRequestDataAccessMapper requestMapper;

    @Override
    public void save(final Member member) {
        members.save(memberMapper.toEntity(member));
    }

    @Override
    public List<Subscriber> findUnrequestedSubscribers(final String opportunityId) {
        return members.findUnrequestedSubscribers(opportunityId).stream().map(memberMapper::toSubscriber).toList();
    }

    @Override
    public Optional<PendingQuote> findForPendingQuote(final Key key) {
        return requests.findPendingWithMember(requestMapper.toId(key)).map(this::toPendingQuote);
    }

    private PendingQuote toPendingQuote(final QuoteRequestEntity request) {
        final MemberEntity member = request.member();
        if (member == null) {
            throw new IllegalStateException("계산할 요청은 회원과 함께 조회해야 합니다.");
        }

        return PendingQuote.builder()
                .request(requestMapper.toDomain(request)).current(memberMapper.toDomain(member)).build();
    }
}
