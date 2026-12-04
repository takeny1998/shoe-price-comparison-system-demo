package kr.system.reselling.shoes.service.member.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.exception.MemberDomainException;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ProviderAccount {

    @NonNull String issuer;

    @NonNull String subject;

    public void validate() {
        if (issuer.isBlank() || subject.isBlank()) {
            throw new MemberDomainException("ProviderAccount의 issuer와 subject는 필수입니다.");
        }
    }

}
