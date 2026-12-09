package com.vulnfollowup.repository;

import com.vulnfollowup.domain.CvssAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CvssAssessmentRepository extends JpaRepository<CvssAssessment, Long> {

    // La valoración vigente de una vulnerabilidad (is_current = true).
    // Solo puede haber una gracias al índice único ux_cvss_current.
    Optional<CvssAssessment> findByVulnerabilityIdAndCurrentTrue(Long vulnerabilityId);

    // Historial de valoraciones, de la más reciente a la más antigua
    List<CvssAssessment> findByVulnerabilityIdOrderByAssessedAtDescIdDesc(Long vulnerabilityId);

    // Las valoraciones vigentes de varias vulnerabilidades en una sola consulta (para el listado)
    List<CvssAssessment> findByVulnerabilityIdInAndCurrentTrue(Collection<Long> vulnerabilityIds);

    // Dashboard: cuántas vulnerabilidades hay de cada severidad (valoración vigente). COUNT ... GROUP BY en la BD.
    // Cada fila es {severidad, cantidad}.
    @org.springframework.data.jpa.repository.Query(
            "select c.severity, count(c) from CvssAssessment c where c.current = true group by c.severity")
    List<Object[]> countBySeverity();
}
