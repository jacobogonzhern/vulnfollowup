package com.vulnfollowup.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Un elemento del fichero JSON de importación (schema ImportRecord del contrato).
 * Las fechas y los valores fijos (versión CVSS, severidad, estado) llegan como texto a propósito:
 * si no son válidos, el error se informa con el número de registro en lugar de tumbar el fichero entero.
 */
public record ImportRecordDto(
        String identifier,
        String title,
        String description,
        String publishedDate,
        List<String> assetNames,
        String cvssVersion,
        String vector,
        BigDecimal baseScore,
        String severity,
        String status,
        List<String> references) {
}
