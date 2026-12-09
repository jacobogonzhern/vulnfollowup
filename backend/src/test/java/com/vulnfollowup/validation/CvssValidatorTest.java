package com.vulnfollowup.validation;

import com.vulnfollowup.domain.Severity;
import com.vulnfollowup.dto.ErrorDetail;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CvssValidatorTest {

    private static final String V31 = "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H";
    private static final String V40 =
            "CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:H/VI:H/VA:H/SC:N/SI:N/SA:N";

    private final CvssValidator validator = new CvssValidator();

    private List<ErrorDetail> run(String version, String vector, String score, Severity severity) {
        return validator.validate(version, vector, score == null ? null : new BigDecimal(score), severity);
    }

    @Test
    void aceptaElEjemploDelEnunciado() {
        assertTrue(run("3.1", V31, "9.8", Severity.CRITICA).isEmpty());
    }

    @Test
    void aceptaUnCasoValidoDeV40() {
        assertTrue(run("4.0", V40, "9.3", Severity.CRITICA).isEmpty());
    }

    @Test
    void rechazaVersion40ConVectorDe31() {
        List<ErrorDetail> errors = run("4.0", V31, "9.8", Severity.CRITICA);
        assertEquals(1, errors.size());
        assertEquals("vector", errors.get(0).getField());
    }

    @Test
    void rechazaBajaConNuevePuntoOcho() {
        List<ErrorDetail> errors = run("3.1", V31, "9.8", Severity.BAJA);
        assertEquals(1, errors.size());
        assertEquals("Con 9.8 la severidad debe ser CRITICA, no BAJA", errors.get(0).getMessage());
    }

    @ParameterizedTest
    @CsvSource({"0.0,NINGUNA", "0.1,BAJA", "3.9,BAJA", "4.0,MEDIA", "6.9,MEDIA",
            "7.0,ALTA", "8.9,ALTA", "9.0,CRITICA", "10.0,CRITICA"})
    void aceptaLosLimitesDeLaEscala(String score, Severity severity) {
        assertTrue(run("3.1", V31, score, severity).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"0.1,NINGUNA", "3.9,MEDIA", "4.0,BAJA", "6.9,ALTA", "7.0,MEDIA", "8.9,CRITICA", "9.0,ALTA"})
    void rechazaLaSeveridadEquivocadaEnLosLimites(String score, Severity severity) {
        assertFalse(run("3.1", V31, score, severity).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.1", "10.1", "7.25"})
    void rechazaPuntuacionesFueraDeRangoOConDosDecimales(String score) {
        assertFalse(run("3.1", V31, score, Severity.ALTA).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H",                // falta A
            "CVSS:3.1/AV:N/AV:L/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H",       // AV repetida
            "CVSS:3.1/AV:X/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H",            // valor no válido
            "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H/ZZ:N"})      // métrica desconocida
    void rechazaVectoresIncorrectos(String vector) {
        assertFalse(run("3.1", vector, "9.8", Severity.CRITICA).isEmpty());
    }

    @Test
    void rechazaUnaVersionNoAdmitida() {
        assertFalse(run("2.0", V31, "9.8", Severity.CRITICA).isEmpty());
    }

    @Test
    void rechazaCamposNulos() {
        assertEquals(4, run(null, null, null, null).size());
    }

    @Test
    void rechazaCamposVacios() {
        assertFalse(run(" ", " ", "9.8", Severity.CRITICA).isEmpty());
    }

    @Test
    void conVariosErroresADaLaVezLosDevuelveTodos() {
        // versión inválida + puntuación fuera de rango + vector vacío
        List<ErrorDetail> errors = run("2.0", "", "10.5", Severity.BAJA);
        assertTrue(errors.stream().anyMatch(e -> e.getField().equals("cvssVersion")));
        assertTrue(errors.stream().anyMatch(e -> e.getField().equals("vector")));
        assertTrue(errors.stream().anyMatch(e -> e.getField().equals("baseScore")));
    }
}
