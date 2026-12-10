package com.vulnfollowup.service;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.Environment;
import com.vulnfollowup.domain.Priority;
import com.vulnfollowup.domain.Severity;
import com.vulnfollowup.domain.Vulnerability;

import java.time.LocalDate;

// Calcula la prioridad según la severidad, el entorno, la exposición y la fecha
public final class PriorityCalculator {

    private PriorityCalculator() {
    }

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

    public static Priority calculate(Vulnerability vulnerability, Severity severity, LocalDate today) {
        boolean prod = false;
        boolean exposed = false;
        for (Asset asset : vulnerability.getAssets()) {
            if (asset.getEnvironment() == Environment.PROD) {
                prod = true;
            }
            if (asset.isInternetExposed()) {
                exposed = true;
            }
        }
        boolean overdue = isOverdue(vulnerability.getStatus().isOpen(), vulnerability.getTargetDate(), today);
        return calculate(severity, prod, exposed, overdue);
    }

    public static boolean isOverdue(boolean open, LocalDate targetDate, LocalDate today) {
        return open && targetDate != null && targetDate.isBefore(today);
    }

    private static int basePoints(Severity severity) {
        if (severity == null) {
            return 0;
        }
        switch (severity) {
            case MEDIA:
                return 1;
            case ALTA:
            case CRITICA:
                return 2;
            default:
                return 0;
        }
    }
}
