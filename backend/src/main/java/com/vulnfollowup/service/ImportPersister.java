package com.vulnfollowup.service;

import com.vulnfollowup.domain.AppUser;
import com.vulnfollowup.domain.Asset;
import com.vulnfollowup.domain.CvssAssessment;
import com.vulnfollowup.domain.Vulnerability;
import com.vulnfollowup.domain.VulnerabilityReference;
import com.vulnfollowup.dto.ImportRecordDto;
import com.vulnfollowup.repository.CvssAssessmentRepository;
import com.vulnfollowup.repository.VulnerabilityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Segunda fase de la importación (A10): guarda los registros YA validados en UNA sola transacción.
 * Si cualquier INSERT falla, se deshacen todos y no queda nada a medias.
 *
 * Es una clase aparte de ImportService a propósito: @Transactional solo funciona cuando se llama a otro bean
 * (a través del proxy de Spring). Si estuviera en ImportService y se llamara con this.persist(...), la
 * anotación se ignoraría. Además, así el import_job y la auditoría quedan FUERA de esta transacción y el
 * rollback no los borra.
 */
@Service
public class ImportPersister {

    private final VulnerabilityRepository vulnerabilityRepository;
    private final CvssAssessmentRepository assessmentRepository;

    public ImportPersister(VulnerabilityRepository vulnerabilityRepository,
                           CvssAssessmentRepository assessmentRepository) {
        this.vulnerabilityRepository = vulnerabilityRepository;
        this.assessmentRepository = assessmentRepository;
    }

    /** Devuelve cuántas vulnerabilidades se han guardado. */
    @Transactional
    public int persist(List<ImportRecordDto> records, Map<String, Asset> assetsByKey, AppUser user) {
        for (ImportRecordDto record : records) {
            Vulnerability vulnerability = new Vulnerability();
            vulnerability.setIdentifier(record.getIdentifier().trim());
            vulnerability.setTitle(record.getTitle().trim());
            vulnerability.setDescription(record.getDescription());
            if (record.getPublishedDate() != null && !record.getPublishedDate().isBlank()) {
                vulnerability.setPublishedDate(LocalDate.parse(record.getPublishedDate().trim()));
            }
            vulnerability.setStatus(ImportValidator.parseStatus(record.getStatus())); // el estado del fichero, no ABIERTA
            vulnerability.setCreatedBy(user);

            Set<Asset> assets = new HashSet<>();
            for (String name : record.getAssetNames()) {
                assets.add(assetsByKey.get(ImportValidator.assetKey(name)));
            }
            vulnerability.setAssets(assets);
            if (record.getReferences() != null) {
                for (String url : record.getReferences()) {
                    if (url != null && !url.isBlank()) {
                        vulnerability.addReference(new VulnerabilityReference(url.trim()));
                    }
                }
            }
            vulnerabilityRepository.saveAndFlush(vulnerability);

            CvssAssessment assessment = new CvssAssessment();
            assessment.setVulnerability(vulnerability);
            assessment.setCvssVersion(record.getCvssVersion().trim());
            assessment.setVector(record.getVector().trim());
            assessment.setBaseScore(record.getBaseScore());
            assessment.setSeverity(ImportValidator.parseSeverity(record.getSeverity()));
            assessment.setCurrent(true); // es la primera valoración: no hay ninguna vigente que sustituir
            assessment.setAssessedBy(user);
            assessmentRepository.saveAndFlush(assessment);
        }
        return records.size();
    }
}
