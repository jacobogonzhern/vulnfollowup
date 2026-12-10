package com.vulnfollowup.repository;

import com.vulnfollowup.domain.Severity;
import com.vulnfollowup.domain.VulnerabilityStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

// Consultas del dashboard con JdbcTemplate
@Repository
public class DashboardDao {

    private final JdbcTemplate jdbc;

    public DashboardDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<Severity, Long> countBySeverity() {
        Map<Severity, Long> result = new EnumMap<>(Severity.class);
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT severity, COUNT(*) AS total FROM cvss_assessment WHERE is_current GROUP BY severity");
        for (Map<String, Object> row : rows) {
            Severity severity = Severity.valueOf((String) row.get("severity"));
            result.put(severity, ((Number) row.get("total")).longValue());
        }
        return result;
    }

    public Map<VulnerabilityStatus, Long> countByStatus() {
        Map<VulnerabilityStatus, Long> result = new EnumMap<>(VulnerabilityStatus.class);
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT status, COUNT(*) AS total FROM vulnerability GROUP BY status");
        for (Map<String, Object> row : rows) {
            VulnerabilityStatus status = VulnerabilityStatus.valueOf((String) row.get("status"));
            result.put(status, ((Number) row.get("total")).longValue());
        }
        return result;
    }

    public long countOverdue(LocalDate today) {
        String sql = "SELECT COUNT(*) FROM vulnerability "
                + "WHERE status IN ('ABIERTA', 'PENDIENTE_REMEDIACION') AND target_date < ?";
        Long count = jdbc.queryForObject(sql, Long.class, Date.valueOf(today));
        return count == null ? 0 : count;
    }
}
