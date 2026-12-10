package com.vulnfollowup.repository;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.AssetStatus;
import com.vulnfollowup.domain.AssetType;
import com.vulnfollowup.domain.Environment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface AssetRepository extends JpaRepository<Asset, Long> {

    boolean existsByNameIgnoreCase(String name);

    List<Asset> findByNameInIgnoreCase(Collection<String> names);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    List<Asset> findByProviderIdInOrderByName(Collection<Long> providerIds);

    @Query("""
            select a from Asset a
            where (:type is null or a.type = :type)
              and (:environment is null or a.environment = :environment)
              and (:status is null or a.status = :status)
              and (:providerId is null or a.provider.id = :providerId)
              and (:search is null or lower(a.name) like :search)
            """)
    Page<Asset> search(@Param("type") AssetType type,
                       @Param("environment") Environment environment,
                       @Param("status") AssetStatus status,
                       @Param("providerId") Long providerId,
                       @Param("search") String search,
                       Pageable pageable);
}
