package com.vulnfollowup.validation;

import com.vulnfollowup.domain.Severity;
import com.vulnfollowup.dto.ErrorDetail;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

@Component
public class CvssValidator {

    private static final Map<String, String> METRICS_31 = new LinkedHashMap<>();
    private static final Map<String, String> METRICS_40 = new LinkedHashMap<>();

    static {
        METRICS_31.put("AV", "NALP");
        METRICS_31.put("AC", "LH");
        METRICS_31.put("PR", "NLH");
        METRICS_31.put("UI", "NR");
        METRICS_31.put("S", "UC");
        METRICS_31.put("C", "HLN");
        METRICS_31.put("I", "HLN");
        METRICS_31.put("A", "HLN");

        METRICS_40.put("AV", "NALP");
        METRICS_40.put("AC", "LH");
        METRICS_40.put("AT", "NP");
        METRICS_40.put("PR", "NLH");
        METRICS_40.put("UI", "NPA");
        METRICS_40.put("VC", "HLN");
        METRICS_40.put("VI", "HLN");
        METRICS_40.put("VA", "HLN");
        METRICS_40.put("SC", "HLN");
        METRICS_40.put("SI", "HLN");
        METRICS_40.put("SA", "HLN");
    }

    // Devuelve la lista de errores de la valoración
    public List<ErrorDetail> validate(String cvssVersion, String vector,
                                      BigDecimal baseScore, Severity severity) {
        List<ErrorDetail> errors = new ArrayList<>();
        String version = checkVersion(cvssVersion, errors);
        checkVector(version, vector, errors);
        BigDecimal score = checkScore(baseScore, errors);
        checkSeverity(score, severity, errors);
        return errors;
    }

    private String checkVersion(String v, List<ErrorDetail> errors) {
        if (v == null || v.isBlank()) {
            errors.add(new ErrorDetail("cvssVersion", "La versión CVSS es obligatoria"));
            return null;
        }
        if (!v.trim().equals("3.1") && !v.trim().equals("4.0")) {
            errors.add(new ErrorDetail("cvssVersion",
                    "Versión CVSS no admitida: " + v + ". Solo se admiten 3.1 y 4.0"));
            return null;
        }
        return v.trim();
    }

    private void checkVector(String version, String vector, List<ErrorDetail> errors) {
        if (vector == null || vector.isBlank()) {
            errors.add(new ErrorDetail("vector", "El vector CVSS es obligatorio"));
            return;
        }
        if (version == null) {
            return;
        }
        String[] parts = vector.trim().split("/", -1);
        if (!parts[0].equals("CVSS:" + version)) {
            errors.add(new ErrorDetail("vector",
                    "El vector debe empezar por CVSS:" + version + "/ porque la versión es " + version));
            return;
        }
        Map<String, String> allowed = version.equals("3.1") ? METRICS_31 : METRICS_40;
        Set<String> seen = new HashSet<>();
        for (int i = 1; i < parts.length; i++) {
            String[] kv = parts[i].split(":", -1);
            if (kv.length != 2 || kv[0].isEmpty()) {
                errors.add(new ErrorDetail("vector", "Métrica mal formada: '" + parts[i] + "'"));
                continue;
            }
            String key = kv[0];
            String value = kv[1];
            if (!allowed.containsKey(key)) {
                errors.add(new ErrorDetail("vector", "La métrica " + key + " no existe en CVSS " + version));
            } else if (!seen.add(key)) {
                errors.add(new ErrorDetail("vector", "La métrica " + key + " está repetida"));
            } else if (value.length() != 1 || !allowed.get(key).contains(value)) {
                errors.add(new ErrorDetail("vector", "Valor no válido en " + key + ":" + value
                        + ". Valores permitidos: " + String.join(", ", allowed.get(key).split(""))));
            }
        }
        for (String key : allowed.keySet()) {
            if (!seen.contains(key)) {
                errors.add(new ErrorDetail("vector", "Falta la métrica obligatoria " + key));
            }
        }
    }

    private BigDecimal checkScore(BigDecimal s, List<ErrorDetail> errors) {
        if (s == null) {
            errors.add(new ErrorDetail("baseScore", "La puntuación base es obligatoria"));
            return null;
        }
        if (s.compareTo(BigDecimal.ZERO) < 0 || s.compareTo(BigDecimal.TEN) > 0) {
            errors.add(new ErrorDetail("baseScore",
                    "La puntuación debe estar entre 0.0 y 10.0 (recibida: " + s.toPlainString() + ")"));
            return null;
        }
        if (s.stripTrailingZeros().scale() > 1) {
            errors.add(new ErrorDetail("baseScore",
                    "La puntuación admite como máximo un decimal (recibida: " + s.toPlainString() + ")"));
            return null;
        }
        return s;
    }

    private void checkSeverity(BigDecimal score, Severity severity, List<ErrorDetail> errors) {
        if (severity == null) {
            errors.add(new ErrorDetail("severity", "La severidad es obligatoria"));
            return;
        }
        if (score == null) {
            return;
        }
        Severity expected = expected(score);
        if (expected != severity) {
            errors.add(new ErrorDetail("severity",
                    "Con " + score.toPlainString() + " la severidad debe ser " + expected + ", no " + severity));
        }
    }

    static Severity expected(BigDecimal s) {
        if (s.compareTo(BigDecimal.ZERO) == 0) {
            return Severity.NINGUNA;
        }
        if (s.compareTo(new BigDecimal("3.9")) <= 0) {
            return Severity.BAJA;
        }
        if (s.compareTo(new BigDecimal("6.9")) <= 0) {
            return Severity.MEDIA;
        }
        if (s.compareTo(new BigDecimal("8.9")) <= 0) {
            return Severity.ALTA;
        }
        return Severity.CRITICA;
    }
}