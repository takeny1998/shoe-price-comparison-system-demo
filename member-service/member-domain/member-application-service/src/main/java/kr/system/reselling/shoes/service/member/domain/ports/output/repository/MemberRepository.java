package kr.system.reselling.shoes.service.member.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.domain.valueobject.MemberId;

import java.util.Optional;

public interface MemberRepository {

    @NonNull Optional<Member> findById(@NonNull MemberId memberId);

    Optional<Member> findByEmail(@NonNull String email);

    @NonNull Optional<Member> findByProviderAccount(@NonNull String issuer, @NonNull String subject);

    boolean existsByEmail(@NonNull String email);

    @NonNull Member save(@NonNull Member member);
}
