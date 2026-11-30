package com.vulnfollowup.service;

import com.vulnfollowup.domain.Priority;
import com.vulnfollowup.domain.Severity;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas de la fórmula de prioridad operativa. No necesitan base de datos. */
class PriorityCalculatorTest {

    @Test
    void sinAjustesLaPrioridadSalePorLaSeveridad() {
        assertEquals(Priority.BAJA, PriorityCalculator.calculate(Severity.BAJA, false, false, false));
        assertEquals(Priority.BAJA, PriorityCalculator.calculate(Severity.NINGUNA, false, false, false));
        assertEquals(Priority.MEDIA, PriorityCalculator.calculate(Severity.MEDIA, false, false, false));
        assertEquals(Priority.ALTA, PriorityCalculator.calculate(Severity.ALTA, false, false, false));
        assertEquals(Priority.ALTA, PriorityCalculator.calculate(Severity.CRITICA, false, false, false));
        assertEquals(Priority.BAJA, PriorityCalculator.calculate(null, false, false, false)); // sin valoración
    }

    @Test
    void cadaAjusteSumaUnPunto() {
        // BAJA (0) + 1 punto = MEDIA, + 2 puntos = ALTA
        assertEquals(Priority.MEDIA, PriorityCalculator.calculate(Severity.BAJA, true, false, false));
        assertEquals(Priority.MEDIA, PriorityCalculator.calculate(Severity.BAJA, false, true, false));
        assertEquals(Priority.MEDIA, PriorityCalculator.calculate(Severity.BAJA, false, false, true));
        assertEquals(Priority.ALTA, PriorityCalculator.calculate(Severity.BAJA, true, true, false));
    }

    @Test
    void unaMediaEnProdExpuestoTieneMasPrioridadQueEnDev() {
        Priority prod = PriorityCalculator.calculate(Severity.MEDIA, true, true, false);
        Priority dev = PriorityCalculator.calculate(Severity.MEDIA, false, false, false);

        assertEquals(Priority.ALTA, prod);
        assertEquals(Priority.MEDIA, dev);
        assertTrue(prod.ordinal() > dev.ordinal());
    }

    @Test
    void laPrioridadNoPasaDeAlta() {
        assertEquals(Priority.ALTA, PriorityCalculator.calculate(Severity.CRITICA, true, true, true));
    }

    @Test
    void soloEstaVencidaSiSigueAbiertaYLaFechaYaPaso() {
        LocalDate hoy = LocalDate.of(2026, 11, 30);

        assertTrue(PriorityCalculator.isOverdue(true, LocalDate.of(2026, 11, 29), hoy));
        assertFalse(PriorityCalculator.isOverdue(true, hoy, hoy));                        // hoy aún no ha vencido
        assertFalse(PriorityCalculator.isOverdue(true, null, hoy));                       // sin fecha
        assertFalse(PriorityCalculator.isOverdue(false, LocalDate.of(2020, 1, 1), hoy));  // ya resuelta
    }
}
