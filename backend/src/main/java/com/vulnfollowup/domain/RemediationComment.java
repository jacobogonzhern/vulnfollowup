package com.vulnfollowup.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Tabla remediation_comment: comentarios de seguimiento, con cambio de estado opcional. */
@Entity
@Table(name = "remediation_comment")
public class RemediationComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vulnerability_id", nullable = false)
    private Vulnerability vulnerability;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private AppUser author;

    @Column(name = "comment", nullable = false, columnDefinition = "text")
    private String comment;

    @Column(length = 500)
    private String evidence;

    // Si el comentario no cambia el estado, statusFrom y statusTo son los dos null
    @Enumerated(EnumType.STRING)
    @Column(name = "status_from", length = 25)
    private VulnerabilityStatus statusFrom;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_to", length = 25)
    private VulnerabilityStatus statusTo;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public RemediationComment() {
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() { return id; }

    public Vulnerability getVulnerability() { return vulnerability; }
    public void setVulnerability(Vulnerability vulnerability) { this.vulnerability = vulnerability; }

    public AppUser getAuthor() { return author; }
    public void setAuthor(AppUser author) { this.author = author; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public String getEvidence() { return evidence; }
    public void setEvidence(String evidence) { this.evidence = evidence; }

    public VulnerabilityStatus getStatusFrom() { return statusFrom; }
    public void setStatusFrom(VulnerabilityStatus statusFrom) { this.statusFrom = statusFrom; }

    public VulnerabilityStatus getStatusTo() { return statusTo; }
    public void setStatusTo(VulnerabilityStatus statusTo) { this.statusTo = statusTo; }

    public LocalDateTime getCreatedAt() { return createdAt; }
}
