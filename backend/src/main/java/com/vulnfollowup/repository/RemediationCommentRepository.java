package com.vulnfollowup.repository;

import com.vulnfollowup.domain.RemediationComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RemediationCommentRepository extends JpaRepository<RemediationComment, Long> {

    List<RemediationComment> findByVulnerabilityIdOrderByCreatedAtDescIdDesc(Long vulnerabilityId);
}
