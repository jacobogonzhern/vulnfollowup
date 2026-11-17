package com.vulnfollowup.dto;

import com.vulnfollowup.domain.RemediationComment;
import com.vulnfollowup.domain.VulnerabilityStatus;

import java.time.LocalDateTime;

/** Comentario de remediación (schema Comment del contrato). statusFrom y statusTo son null si no cambió el estado. */
public record CommentResponse(
        Long id,
        UserSummary author,
        String comment,
        String evidence,
        VulnerabilityStatus statusFrom,
        VulnerabilityStatus statusTo,
        LocalDateTime createdAt) {

    public static CommentResponse from(RemediationComment c) {
        return new CommentResponse(c.getId(), UserSummary.from(c.getAuthor()), c.getComment(), c.getEvidence(),
                c.getStatusFrom(), c.getStatusTo(), c.getCreatedAt());
    }
}
