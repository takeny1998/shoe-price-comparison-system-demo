package kr.system.reselling.shoes.service.member.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.MemberId;
import kr.system.reselling.shoes.service.member.domain.model.discord.DiscordDeliveryTarget;

import java.util.Optional;

public interface DiscordDeliveryTargetRepository {

    @NonNull Optional<DiscordDeliveryTarget> findByMemberId(@NonNull MemberId memberId);

    @NonNull DiscordDeliveryTarget save(@NonNull DiscordDeliveryTarget target);
}
