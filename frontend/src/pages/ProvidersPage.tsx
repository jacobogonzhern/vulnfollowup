import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Layout } from '../components/Layout';
import { providerService } from '../services/providerService';
import type {
  ProviderResponse,
  ProviderCriticality,
  ProviderReportResponse,
} from '../types/provider';
import type { Severity, VulnerabilityStatus } from '../types/vulnerability';

const CRITICALITY_BADGE: Record<ProviderCriticality, { bg: string; color: string; label: string }> = {
  ALTA: { bg: '#fee2e2', color: '#991b1b', label: '▲ ALTA' },
  MEDIA: { bg: '#fef3c7', color: '#92400e', label: '◆ MEDIA' },
  BAJA: { bg: '#dbeafe', color: '#1e40af', label: '▼ BAJA' },
};

const SEVERITY_BADGE: Record<Severity, { bg: string; color: string; label: string }> = {
  CRITICA: { bg: '#fee2e2', color: '#991b1b', label: 'CRÍTICA' },
  ALTA: { bg: '#ffedd5', color: '#9a3412', label: 'ALTA' },
  MEDIA: { bg: '#fef3c7', color: '#92400e', label: 'MEDIA' },
  BAJA: { bg: '#dbeafe', color: '#1e40af', label: 'BAJA' },
  NINGUNA: { bg: '#f1f5f9', color: '#334155', label: 'NINGUNA' },
};

const STATUS_LABEL: Record<VulnerabilityStatus, string> = {
  ABIERTA: 'Abierta',
  PENDIENTE_REMEDIACION: 'En remediación',
  RESUELTA: 'Resuelta',
  CERRADA: 'Cerrada',
};

function readNormalizedRole(): string {
  return (localStorage.getItem('user_role') || 'VIEWER').trim().toUpperCase();
}

export const ProvidersPage: React.FC = () => {
  const navigate = useNavigate();
  const [role, setRole] = useState<string>(readNormalizedRole);
  // En A12, solo ADMIN puede dar de alta y editar proveedores; ANALYST y VIEWER consultan
  const isAdmin = role === 'ADMIN';

  const [providers, setProviders] = useState<ProviderResponse[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // Filtros
  const [search, setSearch] = useState('');
  const [criticalityFilter, setCriticalityFilter] = useState('');
  const [onlyFlagged, setOnlyFlagged] = useState(false);

  // Modal de alta / edición (solo ADMIN)
  const [isFormOpen, setIsFormOpen] = useState(false);
  const [editingProvider, setEditingProvider] = useState<ProviderResponse | null>(null);
  const [name, setName] = useState('');
  const [service, setService] = useState('');
  const [criticality, setCriticality] = useState<ProviderCriticality>('MEDIA');
  const [contractRef, setContractRef] = useState('');
  const [contractEnd, setContractEnd] = useState('');
  const [nextReviewDate, setNextReviewDate] = useState('');
  const [contactName, setContactName] = useState('');
  const [contactEmail, setContactEmail] = useState('');
  const [formError, setFormError] = useState<string | null>(null);
  const [savingForm, setSavingForm] = useState(false);

  // Modal de Informe DORA del proveedor
  const [reportData, setReportData] = useState<ProviderReportResponse | null>(null);
  const [loadingReport, setLoadingReport] = useState(false);
  const [reportError, setReportError] = useState<string | null>(null);

  useEffect(() => {
    const syncRole = () => setRole(readNormalizedRole());
    syncRole();
    window.addEventListener('storage', syncRole);
    window.addEventListener('focus', syncRole);
    return () => {
      window.removeEventListener('storage', syncRole);
      window.removeEventListener('focus', syncRole);
    };
  }, []);

  const loadProviders = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await providerService.getAll();
      setProviders(data);
    } catch {
      setError('No se pudo cargar el registro de proveedores TIC.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadProviders();
  }, []);

  const openCreateModal = () => {
    setEditingProvider(null);
    setName('');
    setService('');
    setCriticality('MEDIA');
    setContractRef('');
    setContractEnd('');
    setNextReviewDate('');
    setContactName('');
    setContactEmail('');
    setFormError(null);
    setIsFormOpen(true);
  };

  const openEditModal = (p: ProviderResponse) => {
    setEditingProvider(p);
    setName(p.name);
    setService(p.service);
    setCriticality(p.criticality);
    setContractRef(p.contractRef || '');
    setContractEnd(p.contractEnd || '');
    setNextReviewDate(p.nextReviewDate || '');
    setContactName(p.contactName || '');
    setContactEmail(p.contactEmail || '');
    setFormError(null);
    setIsFormOpen(true);
  };

  const handleFormSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setFormError(null);

    if (!name.trim() || !service.trim()) {
      setFormError('El nombre del proveedor y el servicio prestado son obligatorios.');
      return;
    }

    if (contactEmail.trim() && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(contactEmail.trim())) {
      setFormError('El formato del correo electrónico de contacto no es válido.');
      return;
    }

    setSavingForm(true);
    try {
      const payload = {
        name: name.trim(),
        service: service.trim(),
        criticality,
        contractRef: contractRef.trim() || null,
        contractEnd: contractEnd || null,
        nextReviewDate: nextReviewDate || null,
        contactName: contactName.trim() || null,
        contactEmail: contactEmail.trim() || null,
      };

      if (editingProvider) {
        await providerService.update(editingProvider.id, payload);
      } else {
        await providerService.create(payload);
      }

      setIsFormOpen(false);
      await loadProviders();
    } catch (err: any) {
      const status = err?.response?.status;
      if (status === 409) {
        setFormError(err?.response?.data?.message || 'Ya existe un proveedor con ese nombre.');
      } else if (status === 403) {
        setFormError('Tu rol no tiene permisos para crear o editar proveedores TIC (solo ADMIN).');
      } else {
        setFormError(err?.response?.data?.message || 'Error al guardar el proveedor TIC.');
      }
    } finally {
      setSavingForm(false);
    }
  };

  const handleOpenReport = async (providerId: number) => {
    setLoadingReport(true);
    setReportError(null);
    setReportData(null);
    try {
      const report = await providerService.getReport(providerId);
      setReportData(report);
    } catch {
      setReportError('No se pudo generar el informe del proveedor seleccionado.');
    } finally {
      setLoadingReport(false);
    }
  };

  const filteredProviders = providers.filter((p) => {
    if (search.trim()) {
      const term = search.trim().toLowerCase();
      const matchName = p.name.toLowerCase().includes(term);
      const matchService = p.service.toLowerCase().includes(term);
      const matchContract = (p.contractRef || '').toLowerCase().includes(term);
      if (!matchName && !matchService && !matchContract) return false;
    }
    if (criticalityFilter && p.criticality !== criticalityFilter) {
      return false;
    }
    if (onlyFlagged && !p.flagged) {
      return false;
    }
    return true;
  });

  const flaggedTotal = providers.filter((p) => p.flagged).length;

  return (
    <Layout>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '1rem', marginBottom: '1.25rem' }}>
        <div>
          <h2 style={{ margin: 0, color: '#0f172a' }}>Proveedores TIC y Cumplimiento DORA</h2>
          <p style={{ margin: '0.25rem 0 0 0', fontSize: '0.9rem', color: '#475569' }}>
            Total registrados: <strong>{providers.length}</strong> · En alerta DORA: <strong style={{ color: '#b91c1c' }}>{flaggedTotal}</strong>
          </p>
        </div>

        {isAdmin && (
          <button
            type="button"
            onClick={openCreateModal}
            style={{
              padding: '0.6rem 1.2rem',
              backgroundColor: '#1d4ed8',
              color: '#ffffff',
              border: 'none',
              borderRadius: '4px',
              fontWeight: 'bold',
              cursor: 'pointer',
            }}
          >
            + Nuevo Proveedor TIC
          </button>
        )}
      </div>

      {!isAdmin && (
        <div
          role="status"
          style={{
            padding: '0.8rem 1rem',
            backgroundColor: '#eff6ff',
            color: '#1e3a8a',
            border: '1px solid #bfdbfe',
            borderRadius: '6px',
            marginBottom: '1.25rem',
            fontSize: '0.9rem',
          }}
        >
          <strong>Consulta de Proveedores TIC ({role}):</strong> El alta y edición de proveedores está reservada al perfil <strong>ADMIN</strong>. Puedes filtrar el registro y generar el informe de vulnerabilidades pendientes de cualquier proveedor.
        </div>
      )}

      {/* Filtros */}
      <section
        aria-label="Filtros de proveedores TIC"
        style={{
          display: 'flex',
          gap: '1rem',
          marginBottom: '1.5rem',
          flexWrap: 'wrap',
          alignItems: 'flex-end',
          backgroundColor: '#ffffff',
          padding: '1rem',
          borderRadius: '6px',
          border: '1px solid #e2e8f0',
        }}
      >
        <div>
          <label htmlFor="prov-search" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold', marginBottom: '0.25rem' }}>
            Buscar proveedor / servicio / contrato
          </label>
          <input
            id="prov-search"
            type="text"
            placeholder="Ej. Cloud Iberia, CT-2026..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', minWidth: '230px' }}
          />
        </div>

        <div>
          <label htmlFor="prov-crit" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold', marginBottom: '0.25rem' }}>
            Criticidad
          </label>
          <select
            id="prov-crit"
            value={criticalityFilter}
            onChange={(e) => setCriticalityFilter(e.target.value)}
            style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
          >
            <option value="">Todas</option>
            <option value="ALTA">Alta</option>
            <option value="MEDIA">Media</option>
            <option value="BAJA">Baja</option>
          </select>
        </div>

        <label style={{ display: 'flex', alignItems: 'center', gap: '0.45rem', paddingBottom: '0.45rem', fontSize: '0.9rem', fontWeight: 'bold', cursor: 'pointer' }}>
          <input
            type="checkbox"
            checked={onlyFlagged}
            onChange={(e) => setOnlyFlagged(e.target.checked)}
          />
          Solo proveedores marcados (DORA)
        </label>
      </section>

      {error && (
        <div role="alert" style={{ padding: '1rem', backgroundColor: '#fee2e2', color: '#991b1b', borderRadius: '6px', marginBottom: '1rem' }}>
          {error}
        </div>
      )}

      {reportError && (
        <div role="alert" style={{ padding: '1rem', backgroundColor: '#fee2e2', color: '#991b1b', borderRadius: '6px', marginBottom: '1rem' }}>
          {reportError}
        </div>
      )}

      {loading ? (
        <p>Cargando proveedores TIC...</p>
      ) : (
        <table style={{ width: '100%', borderCollapse: 'collapse', backgroundColor: '#ffffff', boxShadow: '0 1px 3px rgba(0,0,0,0.1)' }}>
          <thead>
            <tr style={{ backgroundColor: '#e2e8f0', textAlign: 'left' }}>
              <th scope="col" style={{ padding: '0.75rem' }}>Proveedor y Servicio</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Criticidad</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Contrato / Próxima Revisión</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Activos Vinculados</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Estado DORA</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Acciones</th>
            </tr>
          </thead>
          <tbody>
            {filteredProviders.length === 0 ? (
              <tr>
                <td colSpan={6} style={{ padding: '1.5rem', textAlign: 'center', color: '#64748b' }}>
                  No hay proveedores que coincidan con los filtros seleccionados.
                </td>
              </tr>
            ) : (
              filteredProviders.map((prov) => {
                const crit = CRITICALITY_BADGE[prov.criticality];
                return (
                  <tr
                    key={prov.id}
                    style={{
                      borderBottom: '1px solid #e2e8f0',
                      backgroundColor: prov.flagged ? '#fff7ed' : '#ffffff',
                    }}
                  >
                    <td style={{ padding: '0.75rem' }}>
                      <div style={{ fontWeight: 'bold', color: '#0f172a' }}>{prov.name}</div>
                      <div style={{ fontSize: '0.85rem', color: '#475569' }}>{prov.service}</div>
                      {prov.contactName && (
                        <div style={{ fontSize: '0.8rem', color: '#64748b', marginTop: '0.2rem' }}>
                          Contacto: {prov.contactName} {prov.contactEmail ? `(${prov.contactEmail})` : ''}
                        </div>
                      )}
                    </td>

                    <td style={{ padding: '0.75rem', whiteSpace: 'nowrap' }}>
                      <span
                        style={{
                          padding: '0.25rem 0.6rem',
                          borderRadius: '4px',
                          fontSize: '0.8rem',
                          fontWeight: 'bold',
                          backgroundColor: crit.bg,
                          color: crit.color,
                        }}
                      >
                        {crit.label}
                      </span>
                    </td>

                    <td style={{ padding: '0.75rem', fontSize: '0.85rem' }}>
                      <div>
                        Contrato: <strong>{prov.contractRef || 'Sin ref.'}</strong>
                      </div>
                      <div style={{ color: '#475569' }}>Fin: {prov.contractEnd || '—'}</div>
                      <div style={{ color: prov.flagged && prov.flagReasons.some((r) => r.toLowerCase().includes('revisión')) ? '#b91c1c' : '#475569', fontWeight: 'bold' }}>
                        Revisión: {prov.nextReviewDate || 'No fijada'}
                      </div>
                    </td>

                    <td style={{ padding: '0.75rem' }}>
                      {prov.assets.length === 0 ? (
                        <span style={{ fontSize: '0.85rem', color: '#64748b' }}>Sin activos</span>
                      ) : (
                        <div style={{ display: 'flex', gap: '0.35rem', flexWrap: 'wrap' }}>
                          {prov.assets.map((a) => (
                            <span
                              key={a.id}
                              style={{
                                fontSize: '0.75rem',
                                backgroundColor: '#f1f5f9',
                                color: '#334155',
                                padding: '0.15rem 0.45rem',
                                borderRadius: '4px',
                                border: '1px solid #cbd5e1',
                              }}
                            >
                              {a.name} ({a.environment})
                            </span>
                          ))}
                        </div>
                      )}
                    </td>

                    <td style={{ padding: '0.75rem' }}>
                      {prov.flagged ? (
                        <div>
                          <span
                            style={{
                              display: 'inline-block',
                              padding: '0.25rem 0.6rem',
                              borderRadius: '4px',
                              fontSize: '0.8rem',
                              fontWeight: 'bold',
                              backgroundColor: '#fee2e2',
                              color: '#991b1b',
                            }}
                          >
                            ⚠ EN RIESGO (DORA)
                          </span>
                          <ul style={{ margin: '0.35rem 0 0 0', paddingLeft: '1.1rem', fontSize: '0.8rem', color: '#991b1b' }}>
                            {prov.flagReasons.map((reason, idx) => (
                              <li key={idx}>{reason}</li>
                            ))}
                          </ul>
                        </div>
                      ) : (
                        <span
                          style={{
                            padding: '0.25rem 0.6rem',
                            borderRadius: '4px',
                            fontSize: '0.8rem',
                            fontWeight: 'bold',
                            backgroundColor: '#dcfce7',
                            color: '#166534',
                          }}
                        >
                          ✓ Conforme
                        </span>
                      )}
                    </td>

                    <td style={{ padding: '0.75rem', whiteSpace: 'nowrap' }}>
                      <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
                        <button
                          type="button"
                          onClick={() => handleOpenReport(prov.id)}
                          style={{
                            padding: '0.35rem 0.75rem',
                            backgroundColor: '#1e3a8a',
                            color: '#ffffff',
                            border: 'none',
                            borderRadius: '4px',
                            fontWeight: 'bold',
                            cursor: 'pointer',
                          }}
                        >
                          Ver informe
                        </button>

                        {isAdmin && (
                          <button
                            type="button"
                            onClick={() => openEditModal(prov)}
                            style={{
                              padding: '0.35rem 0.75rem',
                              backgroundColor: '#f8fafc',
                              color: '#0f172a',
                              border: '1px solid #cbd5e1',
                              borderRadius: '4px',
                              fontWeight: 'bold',
                              cursor: 'pointer',
                            }}
                          >
                            Editar
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      )}

      {loadingReport && (
        <p style={{ marginTop: '1rem', fontWeight: 'bold', color: '#1e3a8a' }}>
          Generando informe de vulnerabilidades pendientes del proveedor...
        </p>
      )}

      {/* Modal de Informe del Proveedor (GET /api/providers/{id}/report) */}
      {reportData && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="provider-report-title"
          style={{
            position: 'fixed',
            inset: 0,
            backgroundColor: 'rgba(15, 23, 42, 0.55)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: '1rem',
            zIndex: 50,
          }}
        >
          <div
            style={{
              backgroundColor: '#ffffff',
              borderRadius: '8px',
              maxWidth: '860px',
              width: '100%',
              maxHeight: '90vh',
              overflowY: 'auto',
              padding: '1.5rem',
              boxShadow: '0 10px 25px rgba(0,0,0,0.2)',
            }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: '1rem', marginBottom: '1rem' }}>
              <div>
                <h3 id="provider-report-title" style={{ margin: 0, color: '#0f172a' }}>
                  Informe de Seguridad DORA · {reportData.provider.name}
                </h3>
                <p style={{ margin: '0.25rem 0 0 0', fontSize: '0.85rem', color: '#475569' }}>
                  Servicio: {reportData.provider.service} · Generado: {new Date(reportData.generatedAt).toLocaleString('es-ES')}
                </p>
              </div>

              <button
                type="button"
                onClick={() => setReportData(null)}
                style={{
                  padding: '0.4rem 0.85rem',
                  backgroundColor: '#e2e8f0',
                  color: '#0f172a',
                  border: 'none',
                  borderRadius: '4px',
                  fontWeight: 'bold',
                  cursor: 'pointer',
                }}
              >
                Cerrar ✕
              </button>
            </div>

            {reportData.flagged ? (
              <div
                style={{
                  padding: '0.85rem 1rem',
                  backgroundColor: '#fee2e2',
                  color: '#991b1b',
                  border: '1px solid #fca5a5',
                  borderRadius: '6px',
                  marginBottom: '1.25rem',
                }}
              >
                <strong>⚠ Proveedor marcado en riesgo según regla DORA:</strong>
                <ul style={{ margin: '0.35rem 0 0 0', paddingLeft: '1.25rem' }}>
                  {reportData.flagReasons.map((reason, idx) => (
                    <li key={idx}>{reason}</li>
                  ))}
                </ul>
              </div>
            ) : (
              <div
                style={{
                  padding: '0.85rem 1rem',
                  backgroundColor: '#dcfce7',
                  color: '#166534',
                  border: '1px solid #86efac',
                  borderRadius: '6px',
                  marginBottom: '1.25rem',
                }}
              >
                <strong>✓ Sin alertas DORA activas:</strong> El proveedor no presenta criticidad ALTA con vulnerabilidades críticas abiertas ni revisiones vencidas.
              </div>
            )}

            <h4 style={{ margin: '0 0 0.75rem 0', color: '#1e3a8a' }}>
              Vulnerabilidades Pendientes en Activos del Proveedor ({reportData.pending.length})
            </h4>

            {reportData.pending.length === 0 ? (
              <p style={{ color: '#475569', backgroundColor: '#f8fafc', padding: '1rem', borderRadius: '6px', border: '1px solid #e2e8f0' }}>
                No existen vulnerabilidades pendientes de remediación en los activos vinculados a este proveedor.
              </p>
            ) : (
              <table style={{ width: '100%', borderCollapse: 'collapse', border: '1px solid #e2e8f0' }}>
                <thead>
                  <tr style={{ backgroundColor: '#f1f5f9', textAlign: 'left' }}>
                    <th scope="col" style={{ padding: '0.6rem' }}>CVE / ID</th>
                    <th scope="col" style={{ padding: '0.6rem' }}>Título y Activos</th>
                    <th scope="col" style={{ padding: '0.6rem' }}>CVSS</th>
                    <th scope="col" style={{ padding: '0.6rem' }}>Prioridad Operativa</th>
                    <th scope="col" style={{ padding: '0.6rem' }}>Estado / Plazo</th>
                    <th scope="col" style={{ padding: '0.6rem' }}>Detalle</th>
                  </tr>
                </thead>
                <tbody>
                  {reportData.pending.map((item) => {
                    const sev = item.severity ? SEVERITY_BADGE[item.severity] : null;
                    const prio = CRITICALITY_BADGE[item.priority];
                    return (
                      <tr key={item.id} style={{ borderBottom: '1px solid #e2e8f0' }}>
                        <td style={{ padding: '0.6rem', fontWeight: 'bold', color: '#1e3a8a', whiteSpace: 'nowrap' }}>
                          {item.identifier}
                        </td>
                        <td style={{ padding: '0.6rem' }}>
                          <div style={{ fontWeight: 'bold', marginBottom: '0.25rem' }}>{item.title}</div>
                          <div style={{ fontSize: '0.75rem', color: '#475569' }}>
                            Activos: {item.assets.map((a) => `${a.name} (${a.environment})`).join(', ')}
                          </div>
                        </td>
                        <td style={{ padding: '0.6rem', whiteSpace: 'nowrap' }}>
                          {sev ? (
                            <span
                              style={{
                                padding: '0.2rem 0.5rem',
                                borderRadius: '4px',
                                fontSize: '0.75rem',
                                fontWeight: 'bold',
                                backgroundColor: sev.bg,
                                color: sev.color,
                              }}
                            >
                              {sev.label} ({item.baseScore?.toFixed(1)})
                            </span>
                          ) : (
                            '—'
                          )}
                        </td>
                        <td style={{ padding: '0.6rem', whiteSpace: 'nowrap' }}>
                          <span
                            style={{
                              padding: '0.2rem 0.5rem',
                              borderRadius: '4px',
                              fontSize: '0.75rem',
                              fontWeight: 'bold',
                              backgroundColor: prio.bg,
                              color: prio.color,
                            }}
                          >
                            {prio.label}
                          </span>
                        </td>
                        <td style={{ padding: '0.6rem', fontSize: '0.85rem' }}>
                          <div>{STATUS_LABEL[item.status]}</div>
                          <div style={{ color: item.overdue ? '#b91c1c' : '#475569', fontWeight: item.overdue ? 'bold' : 'normal' }}>
                            {item.targetDate ? `Objetivo: ${item.targetDate}` : 'Sin fecha objetivo'}
                            {item.overdue ? ' (VENCIDA)' : ''}
                          </div>
                        </td>
                        <td style={{ padding: '0.6rem' }}>
                          <button
                            type="button"
                            onClick={() => {
                              setReportData(null);
                              navigate(`/vulnerabilities/${item.id}`);
                            }}
                            style={{
                              padding: '0.3rem 0.65rem',
                              backgroundColor: '#f8fafc',
                              color: '#0f172a',
                              border: '1px solid #cbd5e1',
                              borderRadius: '4px',
                              fontWeight: 'bold',
                              cursor: 'pointer',
                            }}
                          >
                            Abrir
                          </button>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            )}
          </div>
        </div>
      )}

      {/* Modal de Alta / Edición de Proveedor TIC (solo ADMIN) */}
      {isFormOpen && isAdmin && (
        <div
          role="dialog"
          aria-modal="true"
          aria-labelledby="provider-form-title"
          style={{
            position: 'fixed',
            inset: 0,
            backgroundColor: 'rgba(15, 23, 42, 0.55)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            padding: '1rem',
            zIndex: 50,
          }}
        >
          <div
            style={{
              backgroundColor: '#ffffff',
              borderRadius: '8px',
              maxWidth: '540px',
              width: '100%',
              padding: '1.5rem',
              boxShadow: '0 10px 25px rgba(0,0,0,0.2)',
            }}
          >
            <h3 id="provider-form-title" style={{ marginTop: 0, color: '#0f172a' }}>
              {editingProvider ? 'Editar Proveedor TIC' : 'Registrar Nuevo Proveedor TIC'}
            </h3>

            {formError && (
              <div role="alert" style={{ padding: '0.7rem', backgroundColor: '#fee2e2', color: '#991b1b', borderRadius: '4px', marginBottom: '1rem', fontSize: '0.9rem' }}>
                {formError}
              </div>
            )}

            <form onSubmit={handleFormSubmit} noValidate>
              <div style={{ marginBottom: '0.85rem' }}>
                <label htmlFor="prov-name" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>
                  Nombre de la empresa / proveedor *
                </label>
                <input
                  id="prov-name"
                  type="text"
                  required
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  style={{ width: '100%', padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', boxSizing: 'border-box' }}
                />
              </div>

              <div style={{ marginBottom: '0.85rem' }}>
                <label htmlFor="prov-service" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>
                  Servicio TIC prestado *
                </label>
                <input
                  id="prov-service"
                  type="text"
                  required
                  value={service}
                  onChange={(e) => setService(e.target.value)}
                  style={{ width: '100%', padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', boxSizing: 'border-box' }}
                />
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.85rem', marginBottom: '0.85rem' }}>
                <div>
                  <label htmlFor="prov-criticality" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>
                    Criticidad DORA *
                  </label>
                  <select
                    id="prov-criticality"
                    value={criticality}
                    onChange={(e) => setCriticality(e.target.value as ProviderCriticality)}
                    style={{ width: '100%', padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', boxSizing: 'border-box' }}
                  >
                    <option value="ALTA">ALTA</option>
                    <option value="MEDIA">MEDIA</option>
                    <option value="BAJA">BAJA</option>
                  </select>
                </div>

                <div>
                  <label htmlFor="prov-contract-ref" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>
                    Referencia de contrato
                  </label>
                  <input
                    id="prov-contract-ref"
                    type="text"
                    placeholder="Ej. CT-2026-014"
                    value={contractRef}
                    onChange={(e) => setContractRef(e.target.value)}
                    style={{ width: '100%', padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', boxSizing: 'border-box' }}
                  />
                </div>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.85rem', marginBottom: '0.85rem' }}>
                <div>
                  <label htmlFor="prov-contract-end" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>
                    Fin de contrato
                  </label>
                  <input
                    id="prov-contract-end"
                    type="date"
                    value={contractEnd}
                    onChange={(e) => setContractEnd(e.target.value)}
                    style={{ width: '100%', padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', boxSizing: 'border-box' }}
                  />
                </div>

                <div>
                  <label htmlFor="prov-next-review" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>
                    Próxima revisión DORA
                  </label>
                  <input
                    id="prov-next-review"
                    type="date"
                    value={nextReviewDate}
                    onChange={(e) => setNextReviewDate(e.target.value)}
                    style={{ width: '100%', padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', boxSizing: 'border-box' }}
                  />
                </div>
              </div>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.85rem', marginBottom: '1.25rem' }}>
                <div>
                  <label htmlFor="prov-contact-name" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>
                    Persona de contacto
                  </label>
                  <input
                    id="prov-contact-name"
                    type="text"
                    value={contactName}
                    onChange={(e) => setContactName(e.target.value)}
                    style={{ width: '100%', padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', boxSizing: 'border-box' }}
                  />
                </div>

                <div>
                  <label htmlFor="prov-contact-email" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>
                    Email de contacto
                  </label>
                  <input
                    id="prov-contact-email"
                    type="email"
                    value={contactEmail}
                    onChange={(e) => setContactEmail(e.target.value)}
                    style={{ width: '100%', padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', boxSizing: 'border-box' }}
                  />
                </div>
              </div>

              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.75rem' }}>
                <button
                  type="button"
                  onClick={() => setIsFormOpen(false)}
                  style={{
                    padding: '0.5rem 1rem',
                    backgroundColor: '#ffffff',
                    color: '#0f172a',
                    border: '1px solid #cbd5e1',
                    borderRadius: '4px',
                    fontWeight: 'bold',
                    cursor: 'pointer',
                  }}
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={savingForm}
                  style={{
                    padding: '0.5rem 1.1rem',
                    backgroundColor: '#1d4ed8',
                    color: '#ffffff',
                    border: 'none',
                    borderRadius: '4px',
                    fontWeight: 'bold',
                    cursor: savingForm ? 'not-allowed' : 'pointer',
                  }}
                >
                  {savingForm ? 'Guardando...' : editingProvider ? 'Guardar cambios' : 'Crear proveedor'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </Layout>
  );
};