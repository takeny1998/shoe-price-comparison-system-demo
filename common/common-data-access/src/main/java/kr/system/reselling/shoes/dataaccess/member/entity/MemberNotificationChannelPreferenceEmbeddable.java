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
public class MemberNotificationChannelPreferenceEmbeddable {

    @Column(name = "channel", nullable = false, length = 32)
    private String channel;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled;
}
