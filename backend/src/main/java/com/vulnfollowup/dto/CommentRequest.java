package com.vulnfollowup.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Comentario o evidencia que no cambia el estado (schema CommentRequest del contrato). */
public record CommentRequest(
        @NotBlank(message = "El comentario es obligatorio")
        String comment,

        @Size(max = 500, message = "La evidencia admite como máximo 500 caracteres")
        String evidence) {
}
