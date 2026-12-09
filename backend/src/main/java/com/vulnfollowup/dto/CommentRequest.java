package com.vulnfollowup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Comentario o evidencia que no cambia el estado (schema CommentRequest del contrato). */
public class CommentRequest {

    @NotBlank(message = "El comentario es obligatorio")
    private String comment;
    @Size(max = 500, message = "La evidencia admite como máximo 500 caracteres")
    private String evidence;

    public CommentRequest() {
    }

    public CommentRequest(String comment, String evidence) {
        this.comment = comment;
        this.evidence = evidence;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getEvidence() {
        return evidence;
    }

    public void setEvidence(String evidence) {
        this.evidence = evidence;
    }
}
