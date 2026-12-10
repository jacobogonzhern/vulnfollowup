package com.vulnfollowup.service;

import com.vulnfollowup.domain.Priority;
import com.vulnfollowup.domain.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PriorityCalculatorTest {

    @Test
    void sinAjustesLaPrioridadSalePorLaSeveridad() {
        assertEquals(Priority.BAJA, PriorityCalculator.calculate(Severity.BAJA, false, false, false));
        assertEquals(Priority.BAJA, PriorityCalculator.calculate(Severity.NINGUNA, false, false, false));
        assertEquals(Priority.MEDIA, PriorityCalculator.calculate(Severity.MEDIA, false, false, false));
        assertEquals(Priority.ALTA, PriorityCalculator.calculate(Severity.ALTA, false, false, false));
        assertEquals(Priority.ALTA, PriorityCalculator.calculate(Severity.CRITICA, false, false, false));
        assertEquals(Priority.BAJA, PriorityCalculator.calculate(null, false, false, false));
    }

    @Test
    void cadaAjusteSumaUnPunto() {
        assertEquals(Priority.MEDIA, PriorityCalculator.calculate(Severity.BAJA, true, false, false));
        assertEquals(Priority.MEDIA, PriorityCalculator.calculate(Severity.BAJA, false, true, false));
        assertEquals(Priority.MEDIA, PriorityCalculator.calculate(Severity.BAJA, false, false, true));
        assertEquals(Priority.ALTA, PriorityCalculator.calculate(Severity.BAJA, true, true, false));
    }

    @Test
    void soloEstaVencidaSiSigueAbiertaYLaFechaYaPaso() {
        LocalDate hoy = LocalDate.of(2026, 11, 30);

        assertTrue(PriorityCalculator.isOverdue(true, LocalDate.of(2026, 11, 29), hoy));
        assertFalse(PriorityCalculator.isOverdue(true, hoy, hoy));
        assertFalse(PriorityCalculator.isOverdue(true, null, hoy));
        assertFalse(PriorityCalculator.isOverdue(false, LocalDate.of(2020, 1, 1), hoy));
    }
}
