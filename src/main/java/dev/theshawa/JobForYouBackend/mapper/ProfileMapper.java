package dev.theshawa.JobForYouBackend.mapper;

import dev.theshawa.JobForYouBackend.dto.CompanyProfileDto;
import dev.theshawa.JobForYouBackend.dto.JobSeekerProfileDto;
import dev.theshawa.JobForYouBackend.entity.CompanyProfileEntity;
import dev.theshawa.JobForYouBackend.entity.JobSeekerProfileEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProfileMapper {
    @Mapping(target = "email", expression = "java(companyProfile.getUserCredential() != null ? companyProfile.getUserCredential().getEmail() : null)")
    CompanyProfileDto toCompanyProfileDto(CompanyProfileEntity companyProfile);

    @Mapping(target = "email", expression = "java(jobSeekerProfile.getUserCredential() != null ? jobSeekerProfile.getUserCredential().getEmail() : null)")
    JobSeekerProfileDto toJobSeekerProfileDto(JobSeekerProfileEntity jobSeekerProfile);
}
