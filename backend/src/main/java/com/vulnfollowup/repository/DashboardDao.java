package com.vulnfollowup.repository;

import com.vulnfollowup.domain.Severity;
import com.vulnfollowup.domain.VulnerabilityStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

/**
 * DAO con JDBC (JdbcTemplate) para las métricas del dashboard.
 *
 * Es el único acceso a datos que NO usa JPA: son consultas de solo lectura que agrupan y cuentan, y en SQL
 * quedan más claras y rápidas que mapear entidades (la base de datos devuelve solo los números, no objetos).
 * El resto de la aplicación sigue con Spring Data JPA (ver docs/DECISIONES.md). JdbcTemplate usa la misma
 * conexión y la misma transacción que JPA, así que ve los mismos datos.
 */
@Repository
public class DashboardDao {

    private final JdbcTemplate jdbc;

    public DashboardDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Vulnerabilidades por severidad de su valoración vigente. Solo salen las severidades que existen. */
    public Map<Severity, Long> countBySeverity() {
        Map<Severity, Long> result = new EnumMap<>(Severity.class);
        jdbc.query("SELECT severity, COUNT(*) AS total FROM cvss_assessment WHERE is_current GROUP BY severity",
                rs -> {
                    result.put(Severity.valueOf(rs.getString("severity")), rs.getLong("total"));
                });
        return result;
    }

    /** Vulnerabilidades por estado. Solo salen los estados que existen. */
    public Map<VulnerabilityStatus, Long> countByStatus() {
        Map<VulnerabilityStatus, Long> result = new EnumMap<>(VulnerabilityStatus.class);
        jdbc.query("SELECT status, COUNT(*) AS total FROM vulnerability GROUP BY status", rs -> {
            result.put(VulnerabilityStatus.valueOf(rs.getString("status")), rs.getLong("total"));
        });
        return result;
    }

    /** Pendientes (ABIERTA o PENDIENTE_REMEDIACION) con la fecha objetivo anterior a {@code today}. */
    public long countOverdue(LocalDate today) {
        String placeholders = String.join(", ", VulnerabilityStatus.OPEN.stream().map(s -> "?").toList());
        Object[] args = new Object[VulnerabilityStatus.OPEN.size() + 1];
        for (int i = 0; i < VulnerabilityStatus.OPEN.size(); i++) {
            args[i] = VulnerabilityStatus.OPEN.get(i).name();
        }
        args[args.length - 1] = java.sql.Date.valueOf(today);
        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM vulnerability WHERE status IN (" + placeholders + ") AND target_date < ?",
                Long.class, args);
        return count == null ? 0 : count;
    }
}
