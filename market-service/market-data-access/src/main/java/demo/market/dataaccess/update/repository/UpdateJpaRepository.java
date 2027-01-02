package demo.market.dataaccess.update.repository;

import demo.common.domain.valueobject.UpdateStatus;
import demo.market.dataaccess.update.entity.UpdateEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UpdateJpaRepository extends JpaRepository<UpdateEntity, UUID> {
    Optional<UpdateEntity> findByReplacementId(UUID replacementId);

    @Query("select u.id as id, u.status as status from UpdateEntity u where u.id in :ids")
    List<StatusView> findStatusesByIds(@Param("ids") List<UUID> ids);

    interface StatusView {
        UUID getId();
        UpdateStatus getStatus();
    }
}
