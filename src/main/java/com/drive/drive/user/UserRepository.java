package com.drive.drive.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    // Optional: the email may belong to nobody
    Optional<UserEntity> findByEmail(String email);

    boolean existsByEmail(String email);
}
