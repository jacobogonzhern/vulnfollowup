package com.vulnfollowup.repository;

import com.vulnfollowup.domain.Asset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** JpaSpecificationExecutor permite combinar los filtros opcionales del listado (ver AssetSpecs). */
public interface AssetRepository extends JpaRepository<Asset, Long>, JpaSpecificationExecutor<Asset> {

    boolean existsByNameIgnoreCase(String name);

    /** Los activos de una importación, buscados por nombre (sin distinguir mayúsculas) en una sola consulta. */
    java.util.List<Asset> findByNameInIgnoreCase(java.util.Collection<String> names);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    /** Los activos de varios proveedores en una sola consulta (para el listado de proveedores). */
    java.util.List<Asset> findByProviderIdInOrderByName(java.util.Collection<Long> providerIds);
}
