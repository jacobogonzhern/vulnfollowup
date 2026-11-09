package com.vulnfollowup.repository;

import com.vulnfollowup.domain.RemediationComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RemediationCommentRepository extends JpaRepository<RemediationComment, Long> {

    // Comentarios de una vulnerabilidad, del más antiguo al más reciente
    List<RemediationComment> findByVulnerabilityIdOrderByCreatedAtAsc(Long vulnerabilityId);
}
