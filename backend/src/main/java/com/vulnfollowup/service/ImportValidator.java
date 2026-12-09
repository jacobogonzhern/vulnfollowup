package com.vulnfollowup.service;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.AssetStatus;
import com.vulnfollowup.domain.Severity;
import com.vulnfollowup.domain.VulnerabilityStatus;
import com.vulnfollowup.dto.ErrorDetail;
import com.vulnfollowup.dto.ImportRecordDto;
import com.vulnfollowup.validation.CvssValidator;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Primera fase de la importación (A10): valida TODOS los registros sin tocar la base de datos.
 * Recoge todos los errores, cada uno con su número de registro (empieza en 1): «Registro 7: …».
 * No guarda nada, así que se puede probar sin base de datos.
 */
@Component
public class ImportValidator {

    private final CvssValidator cvssValidator;

    public ImportValidator(CvssValidator cvssValidator) {
        this.cvssValidator = cvssValidator;
    }

    /** Clave para buscar activos por nombre sin distinguir mayúsculas ni espacios de los extremos. */
    public static String assetKey(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * @param assetsByKey         activos que existen, por assetKey(nombre)
     * @param existingIdentifiers identificadores que ya están en la base de datos
     */
    public List<String> validate(List<ImportRecordDto> records, Map<String, Asset> assetsByKey,
                                 Set<String> existingIdentifiers) {
        List<String> errors = new ArrayList<>();
        Map<String, Integer> firstSeen = new HashMap<>(); // identificador -> número del primer registro
        for (int i = 0; i < records.size(); i++) {
            int number = i + 1;
            ImportRecordDto record = records.get(i);
            if (record == null) {
                errors.add(prefix(number) + "el registro está vacío");
                continue;
            }
            checkText(number, "identifier", record.getIdentifier(), 30, errors);
            checkText(number, "title", record.getTitle(), 200, errors);
            checkIdentifier(number, record.getIdentifier(), firstSeen, existingIdentifiers, errors);
            checkDate(number, record.getPublishedDate(), errors);
            checkAssets(number, record.getAssetNames(), assetsByKey, errors);
            checkCvss(number, record, errors);
            checkStatus(number, record.getStatus(), errors);
        }
        return errors;
    }

    private void checkText(int number, String field, String value, int max, List<String> errors) {
        if (value == null || value.isBlank()) {
            errors.add(prefix(number) + field + ": es obligatorio");
        } else if (value.trim().length() > max) {
            errors.add(prefix(number) + field + ": no puede tener más de " + max + " caracteres");
        }
    }

    private void checkIdentifier(int number, String identifier, Map<String, Integer> firstSeen,
                                 Set<String> existing, List<String> errors) {
        if (identifier == null || identifier.isBlank()) {
            return; // ya informado por checkText
        }
        String id = identifier.trim();
        Integer previous = firstSeen.putIfAbsent(id, number);
        if (previous != null) {
            errors.add(prefix(number) + "identifier: " + id + " está repetido en el fichero (ya aparece en el registro "
                    + previous + ")");
        } else if (existing.contains(id)) {
            errors.add(prefix(number) + "identifier: " + id + " ya existe en la base de datos");
        }
    }

    private void checkDate(int number, String date, List<String> errors) {
        if (date == null || date.isBlank()) {
            return; // opcional
        }
        try {
            LocalDate.parse(date.trim());
        } catch (DateTimeParseException e) {
            errors.add(prefix(number) + "publishedDate: la fecha debe tener el formato AAAA-MM-DD (recibida: " + date + ")");
        }
    }

    private void checkAssets(int number, List<String> names, Map<String, Asset> assetsByKey, List<String> errors) {
        if (names == null || names.isEmpty()) {
            errors.add(prefix(number) + "assetNames: debe indicar al menos un activo");
            return;
        }
        for (String name : names) {
            if (name == null || name.isBlank()) {
                errors.add(prefix(number) + "assetNames: contiene un nombre vacío");
                continue;
            }
            Asset asset = assetsByKey.get(assetKey(name));
            if (asset == null) {
                errors.add(prefix(number) + "assetNames: no existe el activo '" + name.trim() + "'");
            } else if (asset.getStatus() != AssetStatus.ACTIVE) {
                errors.add(prefix(number) + "assetNames: el activo '" + asset.getName() + "' está desactivado");
            }
        }
    }

    /** El CvssValidator de la A08 hace el trabajo; aquí solo se le pone el número de registro a sus mensajes. */
    private void checkCvss(int number, ImportRecordDto record, List<String> errors) {
        Severity severity = parseSeverity(record.getSeverity());
        boolean severityGiven = record.getSeverity() != null && !record.getSeverity().isBlank();
        if (severityGiven && severity == null) {
            errors.add(prefix(number) + "severity: valor no válido '" + record.getSeverity() + "'. Valores permitidos: "
                    + names(Severity.values()));
        }
        for (ErrorDetail e : cvssValidator.validate(record.getCvssVersion(), record.getVector(), record.getBaseScore(), severity)) {
            // Si la severidad no se pudo leer, ya se informó arriba: no repetir «la severidad es obligatoria»
            if (severityGiven && severity == null && e.getField().equals("severity")) {
                continue;
            }
            errors.add(prefix(number) + e.getField() + ": " + e.getMessage());
        }
    }

    /** Los nombres de un enum separados por comas, para los mensajes de error. */
    private String names(Enum<?>[] values) {
        String text = "";
        for (Enum<?> value : values) {
            text = text.isEmpty() ? value.name() : text + ", " + value.name();
        }
        return text;
    }

    private void checkStatus(int number, String status, List<String> errors) {
        if (status == null || status.isBlank()) {
            errors.add(prefix(number) + "status: es obligatorio");
        } else if (parseStatus(status) == null) {
            errors.add(prefix(number) + "status: valor no válido '" + status + "'. Valores permitidos: "
                    + names(VulnerabilityStatus.values()));
        }
    }

    public static Severity parseSeverity(String value) {
        try {
            return value == null ? null : Severity.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static VulnerabilityStatus parseStatus(String value) {
        try {
            return value == null ? null : VulnerabilityStatus.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String prefix(int number) {
        return "Registro " + number + ": ";
    }
}
