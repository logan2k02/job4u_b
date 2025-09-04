package dev.theshawa.JobForYouBackend.repository;

import dev.theshawa.JobForYouBackend.entity.CompanyProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CompanyProfileRepository extends JpaRepository<CompanyProfileEntity, UUID> {

}
