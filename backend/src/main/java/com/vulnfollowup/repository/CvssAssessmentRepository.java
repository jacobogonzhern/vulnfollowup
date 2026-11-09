package com.vulnfollowup.repository;

import com.vulnfollowup.domain.CvssAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CvssAssessmentRepository extends JpaRepository<CvssAssessment, Long> {

    // La valoración vigente de una vulnerabilidad (is_current = true).
    // Solo puede haber una gracias al índice único ux_cvss_current.
    Optional<CvssAssessment> findByVulnerabilityIdAndCurrentTrue(Long vulnerabilityId);
}
