import React, { useState, useEffect } from 'react';
import type { AssetRequest, AssetResponse, AssetType, Environment } from '../types/asset';
import { assetService } from '../services/assetService';

interface Props {
  isOpen: boolean;
  assetToEdit: AssetResponse | null;
  onClose: () => void;
  onSaved: () => void;
}

export const AssetFormModal: React.FC<Props> = ({ isOpen, assetToEdit, onClose, onSaved }) => {
  const [name, setName] = useState('');
  const [type, setType] = useState<AssetType>('SERVIDOR');
  const [owner, setOwner] = useState('');
  const [environment, setEnvironment] = useState<Environment>('PROD');
  const [internetExposed, setInternetExposed] = useState(false);
  const [providerId, setProviderId] = useState<string>('');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [generalError, setGeneralError] = useState<string | null>(null);

  useEffect(() => {
    if (assetToEdit) {
      setName(assetToEdit.name);
      setType(assetToEdit.type);
      setOwner(assetToEdit.owner);
      setEnvironment(assetToEdit.environment);
      setInternetExposed(assetToEdit.internetExposed);
      setProviderId(assetToEdit.provider ? String(assetToEdit.provider.id) : '');
    } else {
      setName('');
      setType('SERVIDOR');
      setOwner('');
      setEnvironment('PROD');
      setInternetExposed(false);
      setProviderId('');
    }
    setFieldErrors({});
    setGeneralError(null);
  }, [assetToEdit, isOpen]);

  if (!isOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setFieldErrors({});
    setGeneralError(null);

    const errors: Record<string, string> = {};
    if (!name.trim()) errors.name = 'El nombre es obligatorio';
    if (!owner.trim()) errors.owner = 'El responsable es obligatorio';
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    const payload: AssetRequest = {
      name: name.trim(),
      type,
      owner: owner.trim(),
      environment,
      internetExposed,
      providerId: providerId ? Number(providerId) : null,
    };

    try {
      if (assetToEdit) {
        await assetService.update(assetToEdit.id, payload);
      } else {
        await assetService.create(payload);
      }
      onSaved();
      onClose();
    } catch (err: any) {
      const status = err.response?.status;
      const data = err.response?.data;

      if (status === 400 && Array.isArray(data?.details)) {
        const apiErrors: Record<string, string> = {};
        data.details.forEach((d: { field: string; message: string }) => {
          apiErrors[d.field] = d.message;
        });
        setFieldErrors(apiErrors);
      } else if (status === 409) {
        setGeneralError(data?.message || 'Ya existe un activo con ese nombre');
      } else {
        setGeneralError('Error al guardar el activo.');
      }
    }
  };

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="modal-title"
      style={{
        position: 'fixed', inset: 0, backgroundColor: 'rgba(15, 23, 42, 0.6)',
        display: 'flex', justifyContent: 'center', alignItems: 'center', zIndex: 50
      }}
    >
      <div style={{ backgroundColor: '#ffffff', padding: '2rem', borderRadius: '8px', width: '460px', color: '#0f172a' }}>
        <h2 id="modal-title" style={{ marginTop: 0 }}>{assetToEdit ? 'Editar Activo' : 'Nuevo Activo'}</h2>

        {generalError && (
          <div role="alert" style={{ color: '#991b1b', backgroundColor: '#fee2e2', padding: '0.75rem', borderRadius: '4px', marginBottom: '1rem' }}>
            {generalError}
          </div>
        )}

        <form onSubmit={handleSubmit} noValidate>
          <div style={{ marginBottom: '1rem' }}>
            <label htmlFor="asset-name" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>Nombre *</label>
            <input
              id="asset-name"
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              aria-invalid={!!fieldErrors.name}
              aria-describedby={fieldErrors.name ? 'error-name' : undefined}
              style={{ width: '100%', padding: '0.5rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
            />
            {fieldErrors.name && <span id="error-name" style={{ color: '#b91c1c', fontSize: '0.85rem' }}>{fieldErrors.name}</span>}
          </div>

          <div style={{ marginBottom: '1rem' }}>
            <label htmlFor="asset-type" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>Tipo *</label>
            <select
              id="asset-type"
              value={type}
              onChange={(e) => setType(e.target.value as AssetType)}
              style={{ width: '100%', padding: '0.5rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
            >
              <option value="SERVIDOR">Servidor</option>
              <option value="API">API</option>
              <option value="BASE_DATOS">Base de Datos</option>
              <option value="APLICACION">Aplicación</option>
              <option value="OTRO">Otro</option>
            </select>
          </div>

          <div style={{ marginBottom: '1rem' }}>
            <label htmlFor="asset-owner" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>Responsable *</label>
            <input
              id="asset-owner"
              type="text"
              value={owner}
              onChange={(e) => setOwner(e.target.value)}
              aria-invalid={!!fieldErrors.owner}
              aria-describedby={fieldErrors.owner ? 'error-owner' : undefined}
              style={{ width: '100%', padding: '0.5rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
            />
            {fieldErrors.owner && <span id="error-owner" style={{ color: '#b91c1c', fontSize: '0.85rem' }}>{fieldErrors.owner}</span>}
          </div>

          <div style={{ marginBottom: '1rem' }}>
            <label htmlFor="asset-env" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>Entorno *</label>
            <select
              id="asset-env"
              value={environment}
              onChange={(e) => setEnvironment(e.target.value as Environment)}
              style={{ width: '100%', padding: '0.5rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
            >
              <option value="PROD">PROD</option>
              <option value="PRE">PRE</option>
              <option value="DEV">DEV</option>
            </select>
          </div>

          <div style={{ marginBottom: '1rem' }}>
            <label htmlFor="asset-provider" style={{ display: 'block', fontWeight: 'bold', marginBottom: '0.25rem' }}>ID Proveedor TIC (Opcional)</label>
            <input
              id="asset-provider"
              type="number"
              value={providerId}
              onChange={(e) => setProviderId(e.target.value)}
              placeholder="Ej. 1 (HostingSur S.L.)"
              style={{ width: '100%', padding: '0.5rem', border: '1px solid #cbd5e1', borderRadius: '4px' }}
            />
          </div>

          <div style={{ marginBottom: '1.5rem' }}>
            <label style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <input
                type="checkbox"
                checked={internetExposed}
                onChange={(e) => setInternetExposed(e.target.checked)}
              />
              Expuesto a Internet
            </label>
          </div>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.75rem' }}>
            <button type="button" onClick={onClose} style={{ padding: '0.5rem 1rem', cursor: 'pointer' }}>Cancelar</button>
            <button
              type="submit"
              style={{ padding: '0.5rem 1rem', backgroundColor: '#1d4ed8', color: '#ffffff', border: 'none', borderRadius: '4px', cursor: 'pointer' }}
            >
              Guardar
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};