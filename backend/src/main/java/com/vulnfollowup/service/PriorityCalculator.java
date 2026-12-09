package com.vulnfollowup.service;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.Environment;
import com.vulnfollowup.domain.Priority;
import com.vulnfollowup.domain.Severity;
import com.vulnfollowup.domain.Vulnerability;

import java.time.LocalDate;
import java.util.Collection;

/**
 * Calcula la prioridad operativa de una vulnerabilidad.
 *
 * La severidad CVSS dice lo grave que es el fallo EN TEORÍA. La prioridad dice lo urgente que es
 * arreglarlo EN NUESTRA EMPRESA, según dónde está y si vamos tarde.
 *
 * Fórmula:
 *   1. Puntos de partida según la severidad CVSS:
 *        NINGUNA o BAJA = 0,  MEDIA = 1,  ALTA o CRITICA = 2   (sin valoración = 0)
 *   2. Se suma 1 por cada una de estas condiciones:
 *        - algún activo afectado es de PROD,
 *        - algún activo afectado está expuesto a Internet,
 *        - la fecha objetivo ya ha pasado (solo si la vulnerabilidad sigue pendiente).
 *   3. Resultado (el máximo es ALTA):  0 = BAJA,  1 = MEDIA,  2 o más = ALTA.
 *
 * Ejemplo: una MEDIA (1) en un activo de PROD (+1) expuesto a Internet (+1) = 3 = ALTA,
 * pero la misma MEDIA en un activo de DEV no expuesto = 1 = MEDIA.
 */
public final class PriorityCalculator {

    private PriorityCalculator() {
    }

    /** La fórmula pura: no toca la base de datos, así que se prueba con facilidad. */
    public static Priority calculate(Severity severity, boolean prod, boolean internetExposed, boolean overdue) {
        int points = basePoints(severity);
        if (prod) {
            points++;
        }
        if (internetExposed) {
            points++;
        }
        if (overdue) {
            points++;
        }
        if (points >= 2) {
            return Priority.ALTA;
        }
        return points == 1 ? Priority.MEDIA : Priority.BAJA;
    }

    /** Lo mismo, pero partiendo de la vulnerabilidad y sus activos. */
    public static Priority calculate(Vulnerability vulnerability, Severity severity, LocalDate today) {
        return calculate(severity, vulnerability.getAssets(), vulnerability.getStatus().isOpen(),
                vulnerability.getTargetDate(), today);
    }

    public static Priority calculate(Severity severity, Collection<Asset> assets, boolean open,
                                     LocalDate targetDate, LocalDate today) {
        boolean prod = false;
        boolean exposed = false;
        for (Asset asset : assets) {
            if (asset.getEnvironment() == Environment.PROD) {
                prod = true;
            }
            if (asset.isInternetExposed()) {
                exposed = true;
            }
        }
        boolean overdue = isOverdue(open, targetDate, today);
        return calculate(severity, prod, exposed, overdue);
    }

    /** Vencida = sigue pendiente y su fecha objetivo es anterior a hoy. */
    public static boolean isOverdue(boolean open, LocalDate targetDate, LocalDate today) {
        return open && targetDate != null && targetDate.isBefore(today);
    }

    private static int basePoints(Severity severity) {
        if (severity == null) {
            return 0;
        }
        return switch (severity) {
            case NINGUNA, BAJA -> 0;
            case MEDIA -> 1;
            case ALTA, CRITICA -> 2;
        };
    }
}
