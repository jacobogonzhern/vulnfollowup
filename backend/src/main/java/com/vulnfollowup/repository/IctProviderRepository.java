package com.vulnfollowup.repository;

import com.vulnfollowup.domain.Criticality;
import com.vulnfollowup.domain.IctProvider;
import com.vulnfollowup.domain.VulnerabilityStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface IctProviderRepository extends JpaRepository<IctProvider, Long> {

    List<IctProvider> findAllByOrderByNameAsc();

    List<IctProvider> findByCriticalityOrderByNameAsc(Criticality criticality);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    /**
     * Ids de los proveedores que tienen alguna vulnerabilidad CRITICA (valoración vigente) todavía pendiente
     * en alguno de sus activos. Una sola consulta para todos los proveedores.
     */
    @Query("""
            select distinct a.provider.id
            from Vulnerability v
            join v.assets a
            join CvssAssessment c on c.vulnerability = v
            where c.current = true
              and c.severity = com.vulnfollowup.domain.Severity.CRITICA
              and v.status in :openStatuses
              and a.provider is not null
            """)
    Set<Long> findProviderIdsWithOpenCritical(@Param("openStatuses") Collection<VulnerabilityStatus> openStatuses);
}
