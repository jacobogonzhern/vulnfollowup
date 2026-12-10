package com.vulnfollowup.repository;

import com.vulnfollowup.domain.CvssAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CvssAssessmentRepository extends JpaRepository<CvssAssessment, Long> {

    Optional<CvssAssessment> findByVulnerabilityIdAndCurrentTrue(Long vulnerabilityId);

    List<CvssAssessment> findByVulnerabilityIdOrderByAssessedAtDescIdDesc(Long vulnerabilityId);

    List<CvssAssessment> findByVulnerabilityIdInAndCurrentTrue(Collection<Long> vulnerabilityIds);

}
