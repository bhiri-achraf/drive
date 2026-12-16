package com.drive.drive.sharelink;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShareLinkRepository extends JpaRepository<ShareLinkEntity, Long> {

    Optional<ShareLinkEntity> findByTokenHash(String tokenHash);

    List<ShareLinkEntity> findByItemIdOrderByCreatedAtDesc(Long itemId);

    Optional<ShareLinkEntity> findByIdAndItemId(Long id, Long itemId);
}
