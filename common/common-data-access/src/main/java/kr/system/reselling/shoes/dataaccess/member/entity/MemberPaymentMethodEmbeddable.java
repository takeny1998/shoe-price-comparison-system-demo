package kr.system.reselling.shoes.dataaccess.member.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@EqualsAndHashCode
public class MemberPaymentMethodEmbeddable {

    @Column(name = "category_name", nullable = false)
    private String categoryName;

    @Column(name = "provider_name")
    private String providerName;
}
