package com.vulnfollowup.service;

import com.vulnfollowup.domain.Severity;
import com.vulnfollowup.domain.VulnerabilityStatus;
import com.vulnfollowup.dto.DashboardSummary;
import com.vulnfollowup.repository.DashboardDao;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

/**
 * Métricas del dashboard. Los recuentos los hace la base de datos (COUNT ... GROUP BY) a través de
 * {@link DashboardDao}, que usa JDBC (JdbcTemplate): no se cargan las vulnerabilidades en Java para contarlas.
 */
@Service
public class DashboardService {

    private final DashboardDao dashboardDao;
    private final ProviderService providerService;

    public DashboardService(DashboardDao dashboardDao, ProviderService providerService) {
        this.dashboardDao = dashboardDao;
        this.providerService = providerService;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary() {
        // Todas las claves salen siempre (con 0 si no hay ninguna): así el cliente no tiene que comprobar si existen
        Map<Severity, Long> bySeverity = new EnumMap<>(Severity.class);
        for (Severity severity : Severity.values()) {
            bySeverity.put(severity, 0L);
        }
        bySeverity.putAll(dashboardDao.countBySeverity());

        Map<VulnerabilityStatus, Long> byStatus = new EnumMap<>(VulnerabilityStatus.class);
        for (VulnerabilityStatus status : VulnerabilityStatus.values()) {
            byStatus.put(status, 0L);
        }
        byStatus.putAll(dashboardDao.countByStatus());
        long total = 0;
        for (long count : byStatus.values()) {
            total += count;
        }

        long overdue = dashboardDao.countOverdue(LocalDate.now());
        return new DashboardSummary(total, bySeverity, byStatus, overdue, providerService.countFlagged());
    }
}
