import React, { useState, useEffect } from 'react';
import { Layout } from '../components/Layout';
import { AssetFormModal } from '../components/AssetFormModal';
import { assetService } from '../services/assetService';
import type { AssetResponse, AssetStatus } from '../types/asset';

export const AssetsPage: React.FC = () => {
  const [assets, setAssets] = useState<AssetResponse[]>([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(false);

  const [search, setSearch] = useState('');
  const [typeFilter, setTypeFilter] = useState('');
  const [envFilter, setEnvFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingAsset, setEditingAsset] = useState<AssetResponse | null>(null);

  const role = localStorage.getItem('user_role') || 'VIEWER';
  const canEdit = role === 'ADMIN' || role === 'ANALYST';

  const loadAssets = async () => {
    setLoading(true);
    try {
      const data = await assetService.getAll({
        search,
        type: typeFilter,
        environment: envFilter,
        status: statusFilter,
        page,
        size: 10,
      });
      setAssets(data.content);
      setTotalPages(data.totalPages);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAssets();
  }, [search, typeFilter, envFilter, statusFilter, page]);

  const handleToggleStatus = async (asset: AssetResponse) => {
    const newStatus: AssetStatus = asset.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    await assetService.changeStatus(asset.id, newStatus);
    loadAssets();
  };

  return (
    <Layout>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.5rem' }}>
        <h2 style={{ margin: 0, color: '#0f172a' }}>Inventario de Activos (CU2)</h2>
        {canEdit && (
          <button
            onClick={() => { setEditingAsset(null); setIsModalOpen(true); }}
            style={{
              padding: '0.6rem 1.2rem', backgroundColor: '#1d4ed8', color: '#ffffff',
              border: 'none', borderRadius: '4px', fontWeight: 'bold', cursor: 'pointer'
            }}
          >
            + Nuevo Activo
          </button>
        )}
      </div>

      {/* Filtros combinados */}
      <section aria-label="Filtros de activos" style={{ display: 'flex', gap: '1rem', marginBottom: '1.5rem', flexWrap: 'wrap' }}>
        <div>
          <label htmlFor="filter-search" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold' }}>Buscar nombre</label>
          <input
            id="filter-search"
            type="text"
            placeholder="Ej. API de pagos..."
            value={search}
            onChange={(e) => { setPage(0); setSearch(e.target.value); }}
            style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
          />
        </div>

        <div>
          <label htmlFor="filter-type" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold' }}>Tipo</label>
          <select
            id="filter-type"
            value={typeFilter}
            onChange={(e) => { setPage(0); setTypeFilter(e.target.value); }}
            style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
          >
            <option value="">Todos</option>
            <option value="SERVIDOR">Servidor</option>
            <option value="API">API</option>
            <option value="BASE_DATOS">Base de Datos</option>
            <option value="APLICACION">Aplicación</option>
            <option value="OTRO">Otro</option>
          </select>
        </div>

        <div>
          <label htmlFor="filter-env" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold' }}>Entorno</label>
          <select
            id="filter-env"
            value={envFilter}
            onChange={(e) => { setPage(0); setEnvFilter(e.target.value); }}
            style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
          >
            <option value="">Todos</option>
            <option value="PROD">PROD</option>
            <option value="PRE">PRE</option>
            <option value="DEV">DEV</option>
          </select>
        </div>

        <div>
          <label htmlFor="filter-status" style={{ display: 'block', fontSize: '0.85rem', fontWeight: 'bold' }}>Estado</label>
          <select
            id="filter-status"
            value={statusFilter}
            onChange={(e) => { setPage(0); setStatusFilter(e.target.value); }}
            style={{ padding: '0.45rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
          >
            <option value="">Todos</option>
            <option value="ACTIVE">Activo</option>
            <option value="INACTIVE">Inactivo</option>
          </select>
        </div>
      </section>

      {/* Tabla accesible */}
      {loading ? (
        <p>Cargando activos...</p>
      ) : (
        <table style={{ width: '100%', borderCollapse: 'collapse', backgroundColor: '#ffffff', boxShadow: '0 1px 3px rgba(0,0,0,0.1)' }}>
          <thead>
            <tr style={{ backgroundColor: '#e2e8f0', textAlign: 'left' }}>
              <th scope="col" style={{ padding: '0.75rem' }}>Nombre</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Tipo</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Entorno</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Responsable</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Expuesto</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Proveedor TIC</th>
              <th scope="col" style={{ padding: '0.75rem' }}>Estado</th>
              {canEdit && <th scope="col" style={{ padding: '0.75rem' }}>Acciones</th>}
            </tr>
          </thead>
          <tbody>
            {assets.map((asset) => (
              <tr key={asset.id} style={{ borderBottom: '1px solid #e2e8f0' }}>
                <td style={{ padding: '0.75rem', fontWeight: 'bold' }}>{asset.name}</td>
                <td style={{ padding: '0.75rem' }}>{asset.type}</td>
                <td style={{ padding: '0.75rem' }}>{asset.environment}</td>
                <td style={{ padding: '0.75rem' }}>{asset.owner}</td>
                <td style={{ padding: '0.75rem' }}>{asset.internetExposed ? 'Sí' : 'No'}</td>
                <td style={{ padding: '0.75rem' }}>{asset.provider ? asset.provider.name : 'Interno'}</td>
                <td style={{ padding: '0.75rem' }}>
                  <span
                    style={{
                      padding: '0.25rem 0.6rem',
                      borderRadius: '4px',
                      fontSize: '0.8rem',
                      fontWeight: 'bold',
                      backgroundColor: asset.status === 'ACTIVE' ? '#dcfce7' : '#f1f5f9',
                      color: asset.status === 'ACTIVE' ? '#166534' : '#334155',
                    }}
                  >
                    {asset.status === 'ACTIVE' ? '● ACTIVE' : '○ INACTIVE'}
                  </span>
                </td>
                {canEdit && (
                  <td style={{ padding: '0.75rem', display: 'flex', gap: '0.5rem' }}>
                    <button
                      onClick={() => { setEditingAsset(asset); setIsModalOpen(true); }}
                      style={{ padding: '0.35rem 0.7rem', cursor: 'pointer' }}
                    >
                      Editar
                    </button>
                    <button
                      onClick={() => handleToggleStatus(asset)}
                      style={{ padding: '0.35rem 0.7rem', cursor: 'pointer' }}
                    >
                      {asset.status === 'ACTIVE' ? 'Desactivar' : 'Reactivar'}
                    </button>
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      )}

      {/* Paginación */}
      <div style={{ marginTop: '1rem', display: 'flex', gap: '1rem', alignItems: 'center' }}>
        <button disabled={page === 0} onClick={() => setPage(page - 1)}>Anterior</button>
        <span>Página {page + 1} de {totalPages || 1}</span>
        <button disabled={page + 1 >= totalPages} onClick={() => setPage(page + 1)}>Siguiente</button>
      </div>

      <AssetFormModal
        isOpen={isModalOpen}
        assetToEdit={editingAsset}
        onClose={() => setIsModalOpen(false)}
        onSaved={loadAssets}
      />
    </Layout>
  );
};