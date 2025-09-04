package dev.theshawa.JobForYouBackend.repository;

import dev.theshawa.JobForYouBackend.entity.UserCredentialEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserCredentialRepository extends JpaRepository<UserCredentialEntity, UUID> {
    Optional<UserCredentialEntity> findByEmail(String email);

    boolean existsByEmail(String email);
}
