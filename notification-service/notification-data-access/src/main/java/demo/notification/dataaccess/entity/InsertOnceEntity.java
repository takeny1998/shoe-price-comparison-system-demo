package demo.notification.dataaccess.entity;

import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;

import org.springframework.data.domain.Persistable;

/**
 * 같은 키로 다시 저장하면 덮어쓰지 않고 실패하는 행.
 * 키가 미리 정해진 엔티티를 save로 저장하면 JPA는 이미 있는 행을 고치므로, 새 행이라는 것을 직접 알린다.
 */
@MappedSuperclass
public abstract class InsertOnceEntity<K> implements Persistable<K> {
    @Transient
    private boolean stored;

    @Override
    public boolean isNew() {
        return !stored;
    }

    @PostLoad
    @PostPersist
    void markStored() {
        stored = true;
    }
}
