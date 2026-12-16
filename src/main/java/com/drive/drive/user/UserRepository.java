package com.drive.drive.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    // Optional: the email may belong to nobody
    Optional<UserEntity> findByEmail(String email);

    boolean existsByEmail(String email);

    // one SQL statement checks the quota AND adds the bytes, so two uploads at the same time
    // can't both pass the check. Returns 1 if it fit, 0 if the quota is full
    @Modifying(flushAutomatically = true)
    @Query("""
            update UserEntity u set u.storageUsedBytes = u.storageUsedBytes + :bytes
            where u.id = :userId and u.storageUsedBytes + :bytes <= u.storageQuotaBytes""")
    int reserveBytes(Long userId, long bytes);

    // never below 0, even if the numbers ever drift
    @Modifying(flushAutomatically = true)
    @Query("""
            update UserEntity u set u.storageUsedBytes =
                case when u.storageUsedBytes > :bytes then u.storageUsedBytes - :bytes else 0 end
            where u.id = :userId""")
    void releaseBytes(Long userId, long bytes);
}
