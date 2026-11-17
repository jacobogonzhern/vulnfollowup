package com.vulnfollowup.repository;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.AssetStatus;
import com.vulnfollowup.domain.AssetType;
import com.vulnfollowup.domain.Environment;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/** Filtros del listado de activos. Cada filtro solo se aplica si viene relleno; todos se combinan con AND. */
public final class AssetSpecs {

    private AssetSpecs() {
    }

    public static Specification<Asset> filter(AssetType type, Environment environment, AssetStatus status,
                                              Long providerId, String search) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (environment != null) {
                predicates.add(cb.equal(root.get("environment"), environment));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (providerId != null) {
                predicates.add(cb.equal(root.get("provider").get("id"), providerId));
            }
            if (search != null && !search.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + search.trim().toLowerCase() + "%"));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
