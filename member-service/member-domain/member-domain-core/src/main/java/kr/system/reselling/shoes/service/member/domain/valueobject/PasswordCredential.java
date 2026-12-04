package kr.system.reselling.shoes.service.member.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.exception.MemberDomainException;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class PasswordCredential {

    @NonNull String passwordHash;

    public void validate() {
        if (passwordHash.isBlank()) {
            throw new MemberDomainException("패스워드는 필수입니다.");
        }
    }

}
