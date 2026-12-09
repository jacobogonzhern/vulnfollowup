package com.vulnfollowup.service;

import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.Criticality;
import com.vulnfollowup.domain.CvssAssessment;
import com.vulnfollowup.domain.IctProvider;
import com.vulnfollowup.domain.Severity;
import com.vulnfollowup.domain.Vulnerability;
import com.vulnfollowup.domain.VulnerabilityStatus;
import com.vulnfollowup.dto.AssetSummary;
import com.vulnfollowup.dto.PendingVulnerability;
import com.vulnfollowup.dto.ProviderReport;
import com.vulnfollowup.dto.ProviderRequest;
import com.vulnfollowup.dto.ProviderResponse;
import com.vulnfollowup.exception.DuplicateResourceException;
import com.vulnfollowup.exception.ResourceNotFoundException;
import com.vulnfollowup.repository.AssetRepository;
import com.vulnfollowup.repository.CvssAssessmentRepository;
import com.vulnfollowup.repository.IctProviderRepository;
import com.vulnfollowup.repository.VulnerabilityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;

/**
 * Lógica de negocio de los proveedores TIC: alta, edición, consulta, regla DORA e informe.
 * El vínculo con los activos no se hace aquí: se hace desde el activo (providerId en PUT /api/assets/{id}).
 */
@Service
public class ProviderService {

    private final IctProviderRepository providerRepository;
    private final AssetRepository assetRepository;
    private final VulnerabilityRepository vulnerabilityRepository;
    private final CvssAssessmentRepository assessmentRepository;

    public ProviderService(IctProviderRepository providerRepository, AssetRepository assetRepository,
                           VulnerabilityRepository vulnerabilityRepository,
                           CvssAssessmentRepository assessmentRepository) {
        this.providerRepository = providerRepository;
        this.assetRepository = assetRepository;
        this.vulnerabilityRepository = vulnerabilityRepository;
        this.assessmentRepository = assessmentRepository;
    }

    // ---------------------------------------------------------------- regla de negocio DORA

    /**
     * LA REGLA DORA. Devuelve los motivos por los que el proveedor queda marcado; lista vacía = no marcado.
     *   1. Criticidad ALTA y alguna vulnerabilidad CRITICA abierta en sus activos.
     *   2. La fecha de revisión (nextReviewDate) ya ha pasado.
     * Es un método estático que no usa la base de datos: se puede probar pasándole los datos directamente.
     */
    public static List<String> flagReasons(Criticality criticality, boolean hasOpenCritical,
                                           LocalDate nextReviewDate, LocalDate today) {
        List<String> reasons = new ArrayList<>();
        if (criticality == Criticality.ALTA && hasOpenCritical) {
            reasons.add("Criticidad ALTA con vulnerabilidades CRITICA abiertas");
        }
        if (nextReviewDate != null && nextReviewDate.isBefore(today)) {
            reasons.add("Revisión del contrato vencida");
        }
        return reasons;
    }

    /** Cuántos proveedores están marcados (lo usa el dashboard). */
    @Transactional(readOnly = true)
    public long countFlagged() {
        Set<Long> withCritical = providerRepository.findProviderIdsWithOpenCritical(VulnerabilityStatus.OPEN);
        LocalDate today = LocalDate.now();
        long count = 0;
        for (IctProvider provider : providerRepository.findAll()) {
            if (!flagReasons(provider.getCriticality(), withCritical.contains(provider.getId()),
                    provider.getNextReviewDate(), today).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    // ---------------------------------------------------------------- consulta

    /** Listado con sus activos. Filtros opcionales: criticality (en la BD) y flagged (después de aplicar la regla). */
    @Transactional(readOnly = true)
    public List<ProviderResponse> list(Criticality criticality, Boolean flagged) {
        List<IctProvider> providers = criticality == null
                ? providerRepository.findAllByOrderByNameAsc()
                : providerRepository.findByCriticalityOrderByNameAsc(criticality);
        if (providers.isEmpty()) {
            return List.of();
        }

        // Dos consultas para todos los proveedores (en lugar de dos por cada uno)
        Set<Long> withCritical = providerRepository.findProviderIdsWithOpenCritical(VulnerabilityStatus.OPEN);
        List<Long> ids = new ArrayList<>();
        for (IctProvider provider : providers) {
            ids.add(provider.getId());
        }
        Map<Long, List<Asset>> assetsByProvider = new HashMap<>();
        for (Asset asset : assetRepository.findByProviderIdInOrderByName(ids)) {
            assetsByProvider.computeIfAbsent(asset.getProvider().getId(), k -> new ArrayList<>()).add(asset);
        }

        LocalDate today = LocalDate.now();
        List<ProviderResponse> result = new ArrayList<>();
        for (IctProvider provider : providers) {
            List<String> reasons = flagReasons(provider.getCriticality(), withCritical.contains(provider.getId()),
                    provider.getNextReviewDate(), today);
            boolean isFlagged = !reasons.isEmpty();
            if (flagged == null || flagged == isFlagged) {
                result.add(toResponse(provider, reasons, assetsByProvider.getOrDefault(provider.getId(), List.of())));
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public ProviderResponse get(Long id) {
        return toResponse(find(id));
    }

    // ---------------------------------------------------------------- alta y edición

    @Transactional
    public ProviderResponse create(ProviderRequest request) {
        checkNameIsFree(request.getName().trim(), null);
        IctProvider provider = new IctProvider();
        copy(request, provider);
        providerRepository.saveAndFlush(provider);
        return toResponse(provider);
    }

    @Transactional
    public ProviderResponse update(Long id, ProviderRequest request) {
        IctProvider provider = find(id);
        checkNameIsFree(request.getName().trim(), id);
        copy(request, provider);
        providerRepository.saveAndFlush(provider);
        return toResponse(provider);
    }

    // ---------------------------------------------------------------- informe

    /**
     * Informe de un proveedor: sus vulnerabilidades pendientes (ni RESUELTA ni CERRADA), sin repetidas,
     * de mayor a menor puntuación y después por fecha objetivo.
     */
    @Transactional(readOnly = true)
    public ProviderReport report(Long id) {
        IctProvider provider = find(id);
        LocalDate today = LocalDate.now();

        List<Vulnerability> vulnerabilities = vulnerabilityRepository.findPendingByProvider(id, VulnerabilityStatus.OPEN);
        List<Long> ids = new ArrayList<>();
        for (Vulnerability v : vulnerabilities) {
            ids.add(v.getId());
        }
        Map<Long, CvssAssessment> currentById = new HashMap<>();
        if (!ids.isEmpty()) {
            for (CvssAssessment a : assessmentRepository.findByVulnerabilityIdInAndCurrentTrue(ids)) {
                currentById.put(a.getVulnerability().getId(), a);
            }
        }

        List<PendingVulnerability> pending = new ArrayList<>();
        for (Vulnerability v : vulnerabilities) {
            CvssAssessment current = currentById.get(v.getId());
            Severity severity = current == null ? null : current.getSeverity();
            pending.add(new PendingVulnerability(
                    v.getId(), v.getIdentifier(), v.getTitle(), v.getStatus(),
                    current == null ? null : current.getBaseScore(),
                    severity,
                    PriorityCalculator.calculate(v, severity, today),
                    v.getTargetDate(),
                    PriorityCalculator.isOverdue(true, v.getTargetDate(), today),
                    AssetSummary.sortedById(v.getAssets())));
        }
        // Puntuación de mayor a menor (las que no tienen, al final) y, a igualdad, la fecha objetivo más próxima
        pending.sort(Comparator
                .comparing(PendingVulnerability::getBaseScore, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(PendingVulnerability::getTargetDate, Comparator.nullsLast(Comparator.naturalOrder())));

        ProviderResponse providerResponse = toResponse(provider);
        return new ProviderReport(providerResponse, providerResponse.isFlagged(), providerResponse.getFlagReasons(),
                pending, LocalDateTime.now());
    }

    // ---------------------------------------------------------------- ayudas

    private IctProvider find(Long id) {
        return providerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el proveedor con id " + id));
    }

    /** excludeId es el proveedor que se está editando (null al crear), para que no choque consigo mismo. */
    private void checkNameIsFree(String name, Long excludeId) {
        boolean taken = excludeId == null
                ? providerRepository.existsByNameIgnoreCase(name)
                : providerRepository.existsByNameIgnoreCaseAndIdNot(name, excludeId);
        if (taken) {
            throw new DuplicateResourceException("Ya existe un proveedor con el nombre " + name);
        }
    }

    private void copy(ProviderRequest request, IctProvider provider) {
        provider.setName(request.getName().trim());
        provider.setService(request.getService().trim());
        provider.setCriticality(request.getCriticality());
        provider.setContractRef(blankToNull(request.getContractRef()));
        provider.setContractEnd(request.getContractEnd());
        provider.setNextReviewDate(request.getNextReviewDate());
        provider.setContactName(blankToNull(request.getContactName()));
        provider.setContactEmail(blankToNull(request.getContactEmail()));
        provider.setActive(request.getActive() == null || request.getActive());
    }

    private String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    /** Para un solo proveedor (detalle, alta, edición e informe): calcula la regla con su propia consulta. */
    private ProviderResponse toResponse(IctProvider provider) {
        boolean hasCritical = providerRepository.findProviderIdsWithOpenCritical(VulnerabilityStatus.OPEN)
                .contains(provider.getId());
        List<String> reasons = flagReasons(provider.getCriticality(), hasCritical, provider.getNextReviewDate(),
                LocalDate.now());
        List<Asset> assets = assetRepository.findByProviderIdInOrderByName(List.of(provider.getId()));
        return toResponse(provider, reasons, assets);
    }

    private ProviderResponse toResponse(IctProvider p, List<String> reasons, List<Asset> assets) {
        return new ProviderResponse(p.getId(), p.getName(), p.getService(), p.getCriticality(), p.getContractRef(),
                p.getContractEnd(), p.getNextReviewDate(), p.getContactName(), p.getContactEmail(), p.isActive(),
                !reasons.isEmpty(), reasons, AssetSummary.listOf(assets));
    }
}
