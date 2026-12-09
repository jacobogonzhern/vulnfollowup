package com.vulnfollowup.service;

import com.vulnfollowup.domain.Severity;
import com.vulnfollowup.domain.VulnerabilityStatus;
import com.vulnfollowup.dto.DashboardSummary;
import com.vulnfollowup.repository.CvssAssessmentRepository;
import com.vulnfollowup.repository.VulnerabilityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Métricas del dashboard. Los recuentos los hace la base de datos (COUNT ... GROUP BY):
 * no se cargan las vulnerabilidades en Java para contarlas.
 */
@Service
public class DashboardService {

    private final VulnerabilityRepository vulnerabilityRepository;
    private final CvssAssessmentRepository assessmentRepository;
    private final ProviderService providerService;

    public DashboardService(VulnerabilityRepository vulnerabilityRepository,
                            CvssAssessmentRepository assessmentRepository, ProviderService providerService) {
        this.vulnerabilityRepository = vulnerabilityRepository;
        this.assessmentRepository = assessmentRepository;
        this.providerService = providerService;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary() {
        // Todas las claves salen siempre (con 0 si no hay ninguna): así el cliente no tiene que comprobar si existen
        Map<Severity, Long> bySeverity = new EnumMap<>(Severity.class);
        for (Severity severity : Severity.values()) {
            bySeverity.put(severity, 0L);
        }
        for (Object[] row : assessmentRepository.countBySeverity()) {
            bySeverity.put((Severity) row[0], (Long) row[1]);
        }

        Map<VulnerabilityStatus, Long> byStatus = new EnumMap<>(VulnerabilityStatus.class);
        for (VulnerabilityStatus status : VulnerabilityStatus.values()) {
            byStatus.put(status, 0L);
        }
        long total = 0;
        List<Object[]> statusRows = vulnerabilityRepository.countByStatus();
        for (Object[] row : statusRows) {
            byStatus.put((VulnerabilityStatus) row[0], (Long) row[1]);
            total += (Long) row[1];
        }

        long overdue = vulnerabilityRepository.countOverdue(VulnerabilityStatus.OPEN, LocalDate.now());
        return new DashboardSummary(total, bySeverity, byStatus, overdue, providerService.countFlagged());
    }
}
