package demo.notification.dataaccess.member.mapper;

import demo.notification.application.ports.output.repository.MemberRepository.Subscriber;
import demo.notification.dataaccess.member.entity.MemberEntity;
import demo.notification.domain.entity.Member;

import org.springframework.stereotype.Component;

@Component
public final class MemberDataAccessMapper {
    public MemberEntity toEntity(final Member member) {
        return MemberEntity.builder()
                .memberId(member.id())
                .subscribed(member.subscribed())
                .discountWon(member.discountWon())
                .minimumWon(member.minimumProfitWon())
                .deliveryAvailable(member.deliveryAvailable())
                .build();
    }

    public Member toDomain(final MemberEntity entity) {
        return Member.builder()
                .id(entity.memberId())
                .subscribed(entity.subscribed())
                .discountWon(entity.discountWon())
                .minimumProfitWon(entity.minimumWon())
                .deliveryAvailable(entity.deliveryAvailable())
                .build();
    }

    public Subscriber toSubscriber(final MemberEntity entity) {
        return Subscriber.builder().memberId(entity.memberId()).discountWon(entity.discountWon()).build();
    }
}
