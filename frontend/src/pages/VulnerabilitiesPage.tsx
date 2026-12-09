import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Layout } from '../components/Layout';
import { vulnerabilityService } from '../services/vulnerabilityService';
import type {
  VulnerabilitySummary,
  AssetSummary,
  UserSummary,
  Severity,
  VulnerabilityStatus,
} from '../types/vulnerability';

const SEVERITY_BADGE: Record<Severity, { bg: string; color: string; label: string }> = {
  CRITICA: { bg: '#fee2e2', color: '#991b1b', label: '▲ CRÍTICA' },
  ALTA: { bg: '#ffedd5', color: '#9a3412', label: '● ALTA' },
  MEDIA: { bg: '#fef3c7', color: '#92400e', label: '◆ MEDIA' },
  BAJA: { bg: '#dbeafe', color: '#1e40af', label: '▼ BAJA' },
  NINGUNA: { bg: '#f1f5f9', color: '#334155', label: '○ NINGUNA' },
};

const STATUS_BADGE: Record<VulnerabilityStatus, { bg: string; color: string; label: string }> = {
  ABIERTA: { bg: '#fee2e2', color: '#991b1b', label: 'Abierta' },
  PENDIENTE_REMEDIACION: { bg: '#fef3c7', color: '#92400e', label: 'En remediación' },
  RESUELTA: { bg: '#dcfce7', color: '#166534', label: 'Resuelta' },
  CERRADA: { bg: '#e2e8f0', color: '#1e293b', label: 'Cerrada' },
};

function readNormalizedRole(): string {
  return (localStorage.getItem('user_role') || 'VIEWER').trim().toUpperCase();
}

export const VulnerabilitiesPage: React.FC = () => {
  const navigate = useNavigate();

  const [role, setRole] = useState<string>(readNormalizedRole);
  const canEdit = role === 'ADMIN' || role === 'ANALYST';

  const [vulnerabilities, setVulnerabilities] = useState<VulnerabilitySummary[]>([]);
  const [assetsList, setAssetsList] = useState<AssetSummary[]>([]);
  const [usersList, setUsersList] = useState<UserSummary[]>([]);

  const [page, setPage] = useState(0);
  const [size, setSize] = useState(10);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [search, setSearch] = useState('');
  const [severityFilter, setSeverityFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [assetFilter, setAssetFilter] = useState('');
  const [assigneeFilter, setAssigneeFilter] = useState('');
  const [minScore, setMinScore] = useState('');
  const [maxScore, setMaxScore] = useState('');
  const [sort, setSort] = useState('baseScore,desc');

  // Sincroniza el rol si cambia en localStorage o al volver el foco a la pestaña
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

  useEffect(() => {
    const loadFilterOptions = async () => {
      try {
        const [assetsData, usersData] = await Promise.all([
          vulnerabilityService.getAssetsForFilter(),
          canEdit ? vulnerabilityService.getUsersForFilter() : Promise.resolve([]),
        ]);
        setAssetsList(assetsData);
        setUsersList(usersData);
      } catch {
        // No bloquea el listado si falla la carga de catálogos
      }
    };
    loadFilterOptions();
  }, [canEdit]);

  const loadVulnerabilities = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await vulnerabilityService.getAll({
        search,
        severity: severityFilter,
        status: statusFilter,
        assetId: assetFilter,
        assigneeId: assigneeFilter,
        minScore,
        maxScore,
        page,
        size,
        sort,
      });
      setVulnerabilities(data.content);
      setTotalElements(data.totalElements);
      setTotalPages(data.totalPages);
    } catch (err: any) {
      if (err?.response?.status === 401) {
        setError('Tu sesión ha caducado. Vuelve a iniciar sesión.');
      } else {
        setError('No se pudieron cargar las vulnerabilidades. Comprueba la conexión con el servidor.');
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadVulnerabilities();
  }, [search, severityFilter, statusFilter, assetFilter, assigneeFilter, minScore, maxScore, page, size, sort]);

  const handleResetFilters = () => {
    setSearch('');
    setSeverityFilter('');
    setStatusFilter('');
    setAssetFilter('');
    setAssigneeFilter('');
    setMinScore('');
    setMaxScore('');
    setSort('baseScore,desc');
    setPage(0);
  };

  const hasActiveFilters = Boolean(
    search || severityFilter || statusFilter || assetFilter || assigneeFilter || minScore || maxScore
  );

  return (
    <Layout>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.5rem' }}>
        <div>
          <h2 style={{ margin: 0, color: '#0f172a' }}>Gestión de Vulnerabilidades (CU3)</h2>
          <p style={{ margin: '0.25rem 0 0 0', fontSize: '0.9rem', color: '#475569' }}>
            Total encontradas: <strong>{totalElements}</strong>
          </p>
        </div>

        {canEdit && (
          <button
            type="button"
            onClick={() => navigate('/vulnerabilities/new')}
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
            + Nueva Vulnerabilidad
          </button>
        )}
      </div>

      <section
        aria-label="Filtros combinados de vulnerabilidades"
        style={{
          backgroundColor: '#f8fafc',
          padding: '1rem',
          borderRadius: '6px',
          border: '1px solid #e2e8f0',
          marginBottom: '1.5rem',
        }}
      >
        <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap', alignItems: 'flex-end' }}>
          <div>
            <label htmlFor="vuln-search" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold', marginBottom: '0.25rem' }}>
              Buscar CVE / Título
            </label>
            <input
              id="vuln-search"
              type="text"
              placeholder="Ej. CVE-2021 o Log4Shell..."
              value={search}
              onChange={(e) => { setPage(0); setSearch(e.target.value); }}
              style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', minWidth: '210px' }}
            />
          </div>

          <div>
            <label htmlFor="vuln-severity" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold', marginBottom: '0.25rem' }}>
              Severidad
            </label>
            <select
              id="vuln-severity"
              value={severityFilter}
              onChange={(e) => { setPage(0); setSeverityFilter(e.target.value); }}
              style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
            >
              <option value="">Todas</option>
              <option value="CRITICA">Crítica (9.0 - 10.0)</option>
              <option value="ALTA">Alta (7.0 - 8.9)</option>
              <option value="MEDIA">Media (4.0 - 6.9)</option>
              <option value="BAJA">Baja (0.1 - 3.9)</option>
              <option value="NINGUNA">Ninguna (0.0)</option>
            </select>
          </div>

          <div>
            <label htmlFor="vuln-status" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold', marginBottom: '0.25rem' }}>
              Estado
            </label>
            <select
              id="vuln-status"
              value={statusFilter}
              onChange={(e) => { setPage(0); setStatusFilter(e.target.value); }}
              style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
            >
              <option value="">Todos</option>
              <option value="ABIERTA">Abierta</option>
              <option value="PENDIENTE_REMEDIACION">Pendiente de remediación</option>
              <option value="RESUELTA">Resuelta</option>
              <option value="CERRADA">Cerrada</option>
            </select>
          </div>

          <div>
            <label htmlFor="vuln-asset" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold', marginBottom: '0.25rem' }}>
              Activo afectado
            </label>
            <select
              id="vuln-asset"
              value={assetFilter}
              onChange={(e) => { setPage(0); setAssetFilter(e.target.value); }}
              style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', maxWidth: '190px' }}
            >
              <option value="">Todos los activos</option>
              {assetsList.map((asset) => (
                <option key={asset.id} value={asset.id}>
                  {asset.name} ({asset.environment})
                </option>
              ))}
            </select>
          </div>

          {canEdit && (
            <div>
              <label htmlFor="vuln-assignee" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold', marginBottom: '0.25rem' }}>
                Responsable
              </label>
              <select
                id="vuln-assignee"
                value={assigneeFilter}
                onChange={(e) => { setPage(0); setAssigneeFilter(e.target.value); }}
                style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', maxWidth: '180px' }}
              >
                <option value="">Todos</option>
                {usersList.map((user) => (
                  <option key={user.id} value={user.id}>
                    {user.fullName}
                  </option>
                ))}
              </select>
            </div>
          )}

          <div style={{ display: 'flex', gap: '0.5rem' }}>
            <div>
              <label htmlFor="vuln-min-score" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold', marginBottom: '0.25rem' }}>
                CVSS Mín
              </label>
              <input
                id="vuln-min-score"
                type="number"
                min="0"
                max="10"
                step="0.1"
                placeholder="0.0"
                value={minScore}
                onChange={(e) => { setPage(0); setMinScore(e.target.value); }}
                style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', width: '70px' }}
              />
            </div>

            <div>
              <label htmlFor="vuln-max-score" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold', marginBottom: '0.25rem' }}>
                CVSS Máx
              </label>
              <input
                id="vuln-max-score"
                type="number"
                min="0"
                max="10"
                step="0.1"
                placeholder="10.0"
                value={maxScore}
                onChange={(e) => { setPage(0); setMaxScore(e.target.value); }}
                style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px', width: '70px' }}
              />
            </div>
          </div>

          <div>
            <label htmlFor="vuln-sort" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold', marginBottom: '0.25rem' }}>
              Ordenar por
            </label>
            <select
              id="vuln-sort"
              value={sort}
              onChange={(e) => { setPage(0); setSort(e.target.value); }}
              style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
            >
              <option value="baseScore,desc">Mayor puntuación CVSS</option>
              <option value="baseScore,asc">Menor puntuación CVSS</option>
              <option value="targetDate,asc">Fecha objetivo más próxima</option>
              <option value="createdAt,desc">Más recientes</option>
              <option value="identifier,asc">Identificador (A-Z)</option>
            </select>
          </div>

          {hasActiveFilters && (
            <button
              type="button"
              onClick={handleResetFilters}
              style={{
                padding: '0.45rem 0.9rem',
                backgroundColor: '#e2e8f0',
                color: '#1e293b',
                border: '1px solid #cbd5e1',
                borderRadius: '4px',
                fontWeight: 'bold',
                cursor: 'pointer',
              }}
            >
              Limpiar filtros
            </button>
          )}
        </div>
      </section>

      {error && (
        <div
          role="alert"
          style={{
            padding: '1rem',
            backgroundColor: '#fee2e2',
            color: '#991b1b',
            borderRadius: '4px',
            marginBottom: '1rem',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
          }}
        >
          <span>{error}</span>
          <button
            type="button"
            onClick={loadVulnerabilities}
            style={{
              padding: '0.35rem 0.75rem',
              backgroundColor: '#ffffff',
              color: '#991b1b',
              border: '1px solid #fca5a5',
              borderRadius: '4px',
              fontWeight: 'bold',
              cursor: 'pointer',
            }}
          >
            Reintentar
          </button>
        </div>
      )}

      {loading ? (
        <p>Cargando vulnerabilidades...</p>
      ) : vulnerabilities.length === 0 ? (
        <div
          style={{
            textAlign: 'center',
            padding: '2.5rem',
            backgroundColor: '#ffffff',
            border: '1px solid #e2e8f0',
            borderRadius: '6px',
          }}
        >
          <p style={{ fontSize: '1rem', color: '#475569', marginBottom: '1rem' }}>
            No se encontraron vulnerabilidades con los filtros seleccionados.
          </p>
          {hasActiveFilters && (
            <button
              type="button"
              onClick={handleResetFilters}
              style={{
                padding: '0.5rem 1rem',
                backgroundColor: '#1d4ed8',
                color: '#ffffff',
                border: 'none',
                borderRadius: '4px',
                fontWeight: 'bold',
                cursor: 'pointer',
              }}
            >
              Restablecer filtros
            </button>
          )}
        </div>
      ) : (
        <table style={{ width: '100%', borderCollapse: 'collapse', backgroundColor: '#ffffff', boxShadow: '0 1px 3px rgba(0,0,0,0.1)' }}>
          <thead>
            <tr style={{ backgroundColor: '#e2e8f0', textAlign: 'left' }}>
              <th scope="col" style={{ padding: '0.75rem' }}>Identificador</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Título y Activos afectados</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Severidad</th>
              <th scope="col" style={{ padding: '0.75rem' }}>CVSS</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Estado</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Responsable</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Fecha Objetivo</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Acciones</th>
            </tr>
          </thead>
          <tbody>
            {vulnerabilities.map((vuln) => {
              const sev = vuln.severity ? SEVERITY_BADGE[vuln.severity] : null;
              const st = STATUS_BADGE[vuln.status];

              return (
                <tr key={vuln.id} style={{ borderBottom: '1px solid #e2e8f0' }}>
                  <td style={{ padding: '0.75rem', fontWeight: 'bold', color: '#1e3a8a', whiteSpace: 'nowrap' }}>
                    {vuln.identifier}
                  </td>
                  <td style={{ padding: '0.75rem' }}>
                    <div style={{ fontWeight: 'bold', color: '#0f172a', marginBottom: '0.35rem' }}>
                      {vuln.title}
                    </div>
                    <div style={{ display: 'flex', gap: '0.35rem', flexWrap: 'wrap' }}>
                      {vuln.assets.map((a) => (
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
                  </td>
                  <td style={{ padding: '0.75rem', whiteSpace: 'nowrap' }}>
                    {sev ? (
                      <span
                        style={{
                          padding: '0.25rem 0.6rem',
                          borderRadius: '4px',
                          fontSize: '0.8rem',
                          fontWeight: 'bold',
                          backgroundColor: sev.bg,
                          color: sev.color,
                        }}
                      >
                        {sev.label}
                      </span>
                    ) : (
                      <span style={{ color: '#64748b', fontSize: '0.85rem' }}>Sin valorar</span>
                    )}
                  </td>
                  <td style={{ padding: '0.75rem', fontWeight: 'bold', fontSize: '0.95rem' }}>
                    {vuln.baseScore !== null ? vuln.baseScore.toFixed(1) : '—'}
                  </td>
                  <td style={{ padding: '0.75rem', whiteSpace: 'nowrap' }}>
                    <span
                      style={{
                        padding: '0.25rem 0.6rem',
                        borderRadius: '4px',
                        fontSize: '0.8rem',
                        fontWeight: 'bold',
                        backgroundColor: st.bg,
                        color: st.color,
                      }}
                    >
                      {st.label}
                    </span>
                  </td>
                  <td style={{ padding: '0.75rem', fontSize: '0.9rem' }}>
                    {vuln.assignee ? vuln.assignee.fullName : <span style={{ color: '#64748b' }}>Sin asignar</span>}
                  </td>
                  <td style={{ padding: '0.75rem', fontSize: '0.9rem', whiteSpace: 'nowrap' }}>
                    {vuln.targetDate || '—'}
                  </td>
                  <td style={{ padding: '0.75rem' }}>
                    <button
                      type="button"
                      onClick={() => navigate(`/vulnerabilities/${vuln.id}`)}
                      aria-label={`Ver detalle de ${vuln.identifier}`}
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
                      Ver detalle
                    </button>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      )}

      <div style={{ marginTop: '1rem', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '1rem' }}>
        <div style={{ display: 'flex', gap: '1rem', alignItems: 'center' }}>
          <button
            type="button"
            disabled={page === 0}
            onClick={() => setPage(page - 1)}
            style={{
              padding: '0.4rem 0.8rem',
              backgroundColor: '#ffffff',
              color: page === 0 ? '#94a3b8' : '#0f172a',
              border: '1px solid #cbd5e1',
              borderRadius: '4px',
              cursor: page === 0 ? 'not-allowed' : 'pointer',
            }}
          >
            Anterior
          </button>
          <span>
            Página <strong>{page + 1}</strong> de <strong>{totalPages || 1}</strong>
          </span>
          <button
            type="button"
            disabled={page + 1 >= totalPages}
            onClick={() => setPage(page + 1)}
            style={{
              padding: '0.4rem 0.8rem',
              backgroundColor: '#ffffff',
              color: page + 1 >= totalPages ? '#94a3b8' : '#0f172a',
              border: '1px solid #cbd5e1',
              borderRadius: '4px',
              cursor: page + 1 >= totalPages ? 'not-allowed' : 'pointer',
            }}
          >
            Siguiente
          </button>
        </div>

        <div>
          <label htmlFor="page-size" style={{ fontSize: '0.85rem', marginRight: '0.5rem' }}>
            Filas por página:
          </label>
          <select
            id="page-size"
            value={size}
            onChange={(e) => { setPage(0); setSize(Number(e.target.value)); }}
            style={{ padding: '0.35rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
          >
            <option value={10}>10</option>
            <option value={20}>20</option>
            <option value={50}>50</option>
          </select>
        </div>
      </div>
    </Layout>
  );
};