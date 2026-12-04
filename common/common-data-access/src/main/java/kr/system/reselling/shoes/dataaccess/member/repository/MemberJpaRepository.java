package kr.system.reselling.shoes.dataaccess.member.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.dataaccess.member.entity.MemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface MemberJpaRepository extends JpaRepository<MemberEntity, UUID> {

    Optional<MemberEntity> findByEmail(@NonNull String email);

    @Query("""
            select distinct member
            from MemberEntity member
            join member.providerAccounts account
            where account.issuer = :issuer
              and account.subject = :subject
            """)
    @NonNull Optional<MemberEntity> findByProviderAccount(
            @Param("issuer") @NonNull String issuer,
            @Param("subject") @NonNull String subject);

    boolean existsByEmail(@NonNull String email);
}
