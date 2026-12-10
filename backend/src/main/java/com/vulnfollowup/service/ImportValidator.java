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

// Comprueba los registros del fichero antes de guardarlos
@Component
public class ImportValidator {

    private final CvssValidator cvssValidator;

    public ImportValidator(CvssValidator cvssValidator) {
        this.cvssValidator = cvssValidator;
    }

    public static String assetKey(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    public List<String> validate(List<ImportRecordDto> records, Map<String, Asset> assetsByKey,
                                 Set<String> existingIdentifiers) {
        List<String> errors = new ArrayList<>();
        Map<String, Integer> firstSeen = new HashMap<>();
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
            checkReferences(number, record.getReferences(), errors);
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
            return;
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
            return;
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

    private void checkCvss(int number, ImportRecordDto record, List<String> errors) {
        Severity severity = parseSeverity(record.getSeverity());
        boolean severityGiven = record.getSeverity() != null && !record.getSeverity().isBlank();
        if (severityGiven && severity == null) {
            errors.add(prefix(number) + "severity: valor no válido '" + record.getSeverity() + "'. Valores permitidos: "
                    + names(Severity.values()));
        }
        for (ErrorDetail e : cvssValidator.validate(record.getCvssVersion(), record.getVector(), record.getBaseScore(), severity)) {
            if (severityGiven && severity == null && e.getField().equals("severity")) {
                continue;
            }
            errors.add(prefix(number) + e.getField() + ": " + e.getMessage());
        }
    }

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

    private void checkReferences(int number, List<String> urls, List<String> errors) {
        if (urls == null) {
            return;
        }
        for (String url : urls) {
            if (url != null && url.trim().length() > 500) {
                errors.add(prefix(number) + "references: cada referencia admite como máximo 500 caracteres");
            }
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
