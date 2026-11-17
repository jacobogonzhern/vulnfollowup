package com.vulnfollowup.service;

import com.vulnfollowup.domain.AppUser;
import com.vulnfollowup.domain.AuditLog;
import com.vulnfollowup.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Auditoría mínima: escribe una fila en audit_log con quién hizo qué sobre qué.
 * Se llama dentro de la transacción de la operación, así que o se guarda todo o no se guarda nada.
 */
@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void log(AppUser user, String action, String entity, Long entityId, String details) {
        AuditLog entry = new AuditLog();
        entry.setUser(user);
        entry.setAction(action);     // máximo 30 caracteres
        entry.setEntity(entity);     // máximo 30 caracteres
        entry.setEntityId(entityId);
        entry.setDetails(details);
        auditLogRepository.save(entry);
    }
}
