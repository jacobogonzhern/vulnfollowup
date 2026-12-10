import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Layout } from '../components/Layout';
import { vulnerabilityService, type DashboardSummary } from '../services/vulnerabilityService';
import type {
  VulnerabilitySummary,
  Severity,
  VulnerabilityStatus,
} from '../types/vulnerability';

const SEVERITY_CONFIG: { key: Severity; label: string; color: string; bar: string }[] = [
  { key: 'CRITICA', label: 'Crítica (9.0 - 10.0)', color: '#991b1b', bar: '#dc2626' },
  { key: 'ALTA', label: 'Alta (7.0 - 8.9)', color: '#9a3412', bar: '#ea580c' },
  { key: 'MEDIA', label: 'Media (4.0 - 6.9)', color: '#92400e', bar: '#d97706' },
  { key: 'BAJA', label: 'Baja (0.1 - 3.9)', color: '#1e40af', bar: '#2563eb' },
  { key: 'NINGUNA', label: 'Ninguna (0.0)', color: '#334155', bar: '#64748b' },
];

const STATUS_BADGE: Record<VulnerabilityStatus, { bg: string; color: string; label: string }> = {
  ABIERTA: { bg: '#fee2e2', color: '#991b1b', label: 'Abierta' },
  PENDIENTE_REMEDIACION: { bg: '#fef3c7', color: '#92400e', label: 'En remediación' },
  RESUELTA: { bg: '#dcfce7', color: '#166534', label: 'Resuelta' },
  CERRADA: { bg: '#e2e8f0', color: '#1e293b', label: 'Cerrada' },
};

function readNormalizedRole(): string {
  return (localStorage.getItem('user_role') || 'VIEWER').trim().toUpperCase();
}

export const DashboardPage: React.FC = () => {
  const navigate = useNavigate();
  const [role, setRole] = useState<string>(readNormalizedRole);
  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [vulnerabilities, setVulnerabilities] = useState<VulnerabilitySummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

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
    const loadDashboard = async () => {
      setLoading(true);
      setError(null);
      try {
        const [summaryData, listData] = await Promise.all([
          vulnerabilityService.getDashboardSummary(),
          vulnerabilityService.getAll({
            page: 0,
            size: 50,
            sort: 'baseScore,desc',
          }),
        ]);
        setSummary(summaryData);
        setVulnerabilities(listData.content);
      } catch {
        setError('No se pudieron cargar las métricas del dashboard.');
      } finally {
        setLoading(false);
      }
    };
    loadDashboard();
  }, []);

  const total = summary?.total ?? 0;
  const openCount = summary?.byStatus.ABIERTA ?? 0;
  const inProgressCount = summary?.byStatus.PENDIENTE_REMEDIACION ?? 0;
  const resolvedOrClosedCount =
    (summary?.byStatus.RESUELTA ?? 0) + (summary?.byStatus.CERRADA ?? 0);
  const overdueCount = summary?.overdue ?? 0;
  const flaggedProvidersCount = summary?.flaggedProviders ?? 0;

  // Conteo de activos más afectados
  const assetCountsMap = new Map<string, { id: number; name: string; environment: string; count: number }>();
  vulnerabilities.forEach((v) => {
    v.assets.forEach((a) => {
      const existing = assetCountsMap.get(String(a.id));
      if (existing) {
        existing.count += 1;
      } else {
        assetCountsMap.set(String(a.id), {
          id: a.id,
          name: a.name,
          environment: a.environment,
          count: 1,
        });
      }
    });
  });
  const topAssets = Array.from(assetCountsMap.values())
    .sort((a, b) => b.count - a.count)
    .slice(0, 5);

  const priorityVulns = vulnerabilities
    .filter((v) => v.status === 'ABIERTA' || v.status === 'PENDIENTE_REMEDIACION')
    .slice(0, 5);

  return (
    <Layout>
      <div style={{ maxWidth: '1100px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '1rem', marginBottom: '1.25rem' }}>
          <div>
            <h2 style={{ margin: 0, color: '#0f172a' }}>Dashboard Ejecutivo de Seguridad (CU5)</h2>
            <p style={{ margin: '0.25rem 0 0 0', fontSize: '0.9rem', color: '#475569' }}>
              Resumen global de vulnerabilidades, plazos de remediación y proveedores TIC (DORA)
            </p>
          </div>

          <button
            type="button"
            onClick={() => navigate('/vulnerabilities')}
            style={{
              padding: '0.55rem 1.1rem',
              backgroundColor: '#1d4ed8',
              color: '#ffffff',
              border: 'none',
              borderRadius: '4px',
              fontWeight: 'bold',
              cursor: 'pointer',
            }}
          >
            Ver listado completo →
          </button>
        </div>

        {role === 'VIEWER' && (
          <div
            role="status"
            style={{
              padding: '0.85rem 1rem',
              backgroundColor: '#eff6ff',
              color: '#1e3a8a',
              border: '1px solid #bfdbfe',
              borderRadius: '6px',
              marginBottom: '1.5rem',
              fontSize: '0.9rem',
            }}
          >
            <strong>Modo de consulta (VIEWER):</strong> Tienes acceso de solo lectura a métricas, listado, ficha técnica e historial de remediación. Las acciones de alta y edición están restringidas.
          </div>
        )}

        {error && (
          <div
            role="alert"
            style={{
              padding: '1rem',
              backgroundColor: '#fee2e2',
              color: '#991b1b',
              borderRadius: '6px',
              marginBottom: '1.5rem',
            }}
          >
            {error}
          </div>
        )}

        {loading ? (
          <p>Cargando indicadores del dashboard...</p>
        ) : (
          <>
            {/* Tarjetas KPI alineadas con GET /api/dashboard/summary (A12) */}
            <div
              style={{
                display: 'grid',
                gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))',
                gap: '1rem',
                marginBottom: '1.5rem',
              }}
            >
              <div style={{ backgroundColor: '#ffffff', padding: '1.25rem', borderRadius: '6px', border: '1px solid #e2e8f0' }}>
                <div style={{ fontSize: '0.85rem', color: '#475569', fontWeight: 'bold' }}>Total registradas</div>
                <div style={{ fontSize: '2rem', fontWeight: 'bold', color: '#0f172a', marginTop: '0.35rem' }}>{total}</div>
              </div>

              <div style={{ backgroundColor: '#ffffff', padding: '1.25rem', borderRadius: '6px', border: '1px solid #e2e8f0' }}>
                <div style={{ fontSize: '0.85rem', color: '#475569', fontWeight: 'bold' }}>Abiertas / En curso</div>
                <div style={{ fontSize: '2rem', fontWeight: 'bold', color: '#d97706', marginTop: '0.35rem' }}>
                  {openCount + inProgressCount}
                </div>
                <div style={{ fontSize: '0.8rem', color: '#64748b', marginTop: '0.2rem' }}>
                  {openCount} abiertas · {inProgressCount} en remediación
                </div>
              </div>

              <div style={{ backgroundColor: '#ffffff', padding: '1.25rem', borderRadius: '6px', border: '1px solid #fecaca' }}>
                <div style={{ fontSize: '0.85rem', color: '#991b1b', fontWeight: 'bold' }}>Fuera de plazo (Overdue)</div>
                <div style={{ fontSize: '2rem', fontWeight: 'bold', color: '#dc2626', marginTop: '0.35rem' }}>
                  {overdueCount}
                </div>
                <div style={{ fontSize: '0.8rem', color: '#64748b', marginTop: '0.2rem' }}>
                  Fecha objetivo vencida
                </div>
              </div>

              <div style={{ backgroundColor: '#ffffff', padding: '1.25rem', borderRadius: '6px', border: '1px solid #fed7aa' }}>
                <div style={{ fontSize: '0.85rem', color: '#9a3412', fontWeight: 'bold' }}>Proveedores en alerta</div>
                <div style={{ fontSize: '2rem', fontWeight: 'bold', color: '#ea580c', marginTop: '0.35rem' }}>
                  {flaggedProvidersCount}
                </div>
                <div style={{ fontSize: '0.8rem', color: '#64748b', marginTop: '0.2rem' }}>
                  Marcados por regla DORA
                </div>
              </div>

              <div style={{ backgroundColor: '#ffffff', padding: '1.25rem', borderRadius: '6px', border: '1px solid #bbf7d0' }}>
                <div style={{ fontSize: '0.85rem', color: '#166534', fontWeight: 'bold' }}>Resueltas / Cerradas</div>
                <div style={{ fontSize: '2rem', fontWeight: 'bold', color: '#16a34a', marginTop: '0.35rem' }}>
                  {resolvedOrClosedCount}
                </div>
              </div>
            </div>

            {/* Distribución por severidad + Top activos */}
            <div
              style={{
                display: 'grid',
                gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))',
                gap: '1.5rem',
                marginBottom: '1.5rem',
              }}
            >
              <section
                style={{
                  backgroundColor: '#ffffff',
                  padding: '1.5rem',
                  borderRadius: '6px',
                  border: '1px solid #e2e8f0',
                }}
              >
                <h3 style={{ marginTop: 0, color: '#1e3a8a' }}>Distribución por Severidad CVSS</h3>
                <div style={{ display: 'flex', flexDirection: 'column', gap: '0.9rem' }}>
                  {SEVERITY_CONFIG.map((item) => {
                    const count = summary?.bySeverity[item.key] ?? 0;
                    const pct = total > 0 ? Math.round((count / total) * 100) : 0;
                    return (
                      <div key={item.key}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.85rem', marginBottom: '0.25rem' }}>
                          <span style={{ fontWeight: 'bold', color: item.color }}>{item.label}</span>
                          <span>
                            <strong>{count}</strong> ({pct}%)
                          </span>
                        </div>
                        <div style={{ width: '100%', height: '10px', backgroundColor: '#f1f5f9', borderRadius: '999px', overflow: 'hidden' }}>
                          <div
                            style={{
                              width: `${pct}%`,
                              height: '100%',
                              backgroundColor: item.bar,
                              borderRadius: '999px',
                            }}
                          />
                        </div>
                      </div>
                    );
                  })}
                </div>
              </section>

              <section
                style={{
                  backgroundColor: '#ffffff',
                  padding: '1.5rem',
                  borderRadius: '6px',
                  border: '1px solid #e2e8f0',
                }}
              >
                <h3 style={{ marginTop: 0, color: '#1e3a8a' }}>Activos con Mayor Exposición</h3>
                {topAssets.length === 0 ? (
                  <p style={{ color: '#64748b', margin: 0 }}>Sin activos afectados registrados.</p>
                ) : (
                  <ul style={{ listStyle: 'none', padding: 0, margin: 0, display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
                    {topAssets.map((asset) => (
                      <li
                        key={asset.id}
                        style={{
                          display: 'flex',
                          justifyContent: 'space-between',
                          alignItems: 'center',
                          padding: '0.7rem 0.9rem',
                          backgroundColor: '#f8fafc',
                          borderRadius: '4px',
                          border: '1px solid #e2e8f0',
                        }}
                      >
                        <div>
                          <div style={{ fontWeight: 'bold', color: '#0f172a' }}>{asset.name}</div>
                          <div style={{ fontSize: '0.8rem', color: '#475569' }}>Entorno: {asset.environment}</div>
                        </div>
                        <span
                          style={{
                            padding: '0.25rem 0.65rem',
                            backgroundColor: '#eff6ff',
                            color: '#1e40af',
                            borderRadius: '999px',
                            fontSize: '0.85rem',
                            fontWeight: 'bold',
                          }}
                        >
                          {asset.count} {asset.count === 1 ? 'vuln.' : 'vulns.'}
                        </span>
                      </li>
                    ))}
                  </ul>
                )}
              </section>
            </div>

            {/* Vulnerabilidades activas prioritarias */}
            <section
              style={{
                backgroundColor: '#ffffff',
                padding: '1.5rem',
                borderRadius: '6px',
                border: '1px solid #e2e8f0',
              }}
            >
              <h3 style={{ marginTop: 0, color: '#1e3a8a' }}>Vulnerabilidades Activas Prioritarias</h3>
              {priorityVulns.length === 0 ? (
                <p style={{ color: '#64748b', margin: 0 }}>No hay vulnerabilidades pendientes de remediación.</p>
              ) : (
                <table style={{ width: '100%', borderCollapse: 'collapse' }}>
                  <thead>
                    <tr style={{ backgroundColor: '#f1f5f9', textAlign: 'left' }}>
                      <th scope="col" style={{ padding: '0.65rem' }}>CVE</th>
                      <th scope="col" style={{ padding: '0.65rem' }}>Título</th>
                      <th scope="col" style={{ padding: '0.65rem' }}>CVSS</th>
                      <th scope="col" style={{ padding: '0.65rem' }}>Estado</th>
                      <th scope="col" style={{ padding: '0.65rem' }}>Acción</th>
                    </tr>
                  </thead>
                  <tbody>
                    {priorityVulns.map((v) => {
                      const st = STATUS_BADGE[v.status];
                      return (
                        <tr key={v.id} style={{ borderBottom: '1px solid #e2e8f0' }}>
                          <td style={{ padding: '0.65rem', fontWeight: 'bold', color: '#1e3a8a', whiteSpace: 'nowrap' }}>
                            {v.identifier}
                          </td>
                          <td style={{ padding: '0.65rem' }}>{v.title}</td>
                          <td style={{ padding: '0.65rem', fontWeight: 'bold' }}>
                            {v.baseScore !== null ? v.baseScore.toFixed(1) : '—'}
                          </td>
                          <td style={{ padding: '0.65rem', whiteSpace: 'nowrap' }}>
                            <span
                              style={{
                                padding: '0.2rem 0.55rem',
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
                          <td style={{ padding: '0.65rem' }}>
                            <button
                              type="button"
                              onClick={() => navigate(`/vulnerabilities/${v.id}`)}
                              style={{
                                padding: '0.3rem 0.7rem',
                                backgroundColor: '#f8fafc',
                                color: '#0f172a',
                                border: '1px solid #cbd5e1',
                                borderRadius: '4px',
                                fontWeight: 'bold',
                                cursor: 'pointer',
                              }}
                            >
                              Consultar
                            </button>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              )}
            </section>
          </>
        )}
      </div>
    </Layout>
  );
};