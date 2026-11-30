package com.vulnfollowup.service;

import com.vulnfollowup.domain.Criticality;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pruebas de la regla DORA (ProviderService.flagReasons). No necesitan base de datos. */
class ProviderRuleTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 30);
    private static final LocalDate FUTURO = LocalDate.of(2027, 6, 1);
    private static final LocalDate PASADO = LocalDate.of(2026, 1, 1);

    @Test
    void criticoConVulnerabilidadesCriticasAbiertasQuedaMarcado() {
        List<String> reasons = ProviderService.flagReasons(Criticality.ALTA, true, FUTURO, HOY);

        assertEquals(List.of("Criticidad ALTA con vulnerabilidades CRITICA abiertas"), reasons);
    }

    @Test
    void revisionVencidaQuedaMarcadoAunqueNoTengaVulnerabilidades() {
        List<String> reasons = ProviderService.flagReasons(Criticality.BAJA, false, PASADO, HOY);

        assertEquals(List.of("Revisión del contrato vencida"), reasons);
    }

    @Test
    void sinNingunaCondicionNoQuedaMarcado() {
        assertTrue(ProviderService.flagReasons(Criticality.ALTA, false, FUTURO, HOY).isEmpty());
        // Vulnerabilidades críticas abiertas pero criticidad MEDIA: la regla solo mira los proveedores ALTA
        assertTrue(ProviderService.flagReasons(Criticality.MEDIA, true, FUTURO, HOY).isEmpty());
        // La revisión es exactamente hoy: todavía no ha pasado
        assertTrue(ProviderService.flagReasons(Criticality.BAJA, false, HOY, HOY).isEmpty());
    }

    @Test
    void conLasDosCondicionesSalenLosDosMotivos() {
        assertEquals(2, ProviderService.flagReasons(Criticality.ALTA, true, PASADO, HOY).size());
    }
}
