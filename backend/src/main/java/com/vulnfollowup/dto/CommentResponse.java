package com.vulnfollowup.dto;

import com.vulnfollowup.domain.RemediationComment;
import com.vulnfollowup.domain.VulnerabilityStatus;

import java.time.LocalDateTime;

/** Comentario de remediación (schema Comment del contrato). statusFrom y statusTo son null si no cambió el estado. */
public class CommentResponse {

    private Long id;
    private UserSummary author;
    private String comment;
    private String evidence;
    private VulnerabilityStatus statusFrom;
    private VulnerabilityStatus statusTo;
    private LocalDateTime createdAt;

    public CommentResponse(Long id, UserSummary author, String comment, String evidence, VulnerabilityStatus statusFrom, VulnerabilityStatus statusTo, LocalDateTime createdAt) {
        this.id = id;
        this.author = author;
        this.comment = comment;
        this.evidence = evidence;
        this.statusFrom = statusFrom;
        this.statusTo = statusTo;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public UserSummary getAuthor() {
        return author;
    }

    public String getComment() {
        return comment;
    }

    public String getEvidence() {
        return evidence;
    }

    public VulnerabilityStatus getStatusFrom() {
        return statusFrom;
    }

    public VulnerabilityStatus getStatusTo() {
        return statusTo;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public static CommentResponse from(RemediationComment c) {
        return new CommentResponse(c.getId(), UserSummary.from(c.getAuthor()), c.getComment(), c.getEvidence(),
                c.getStatusFrom(), c.getStatusTo(), c.getCreatedAt());
    }
}
