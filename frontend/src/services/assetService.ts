import { api } from './api';
import type { AssetPage, AssetRequest, AssetResponse, AssetStatus } from '../types/asset';

const USE_MOCK = true;

export interface AssetFilters {
  type?: string;
  environment?: string;
  status?: string;
  search?: string;
  page?: number;
  size?: number;
}

let mockAssets: AssetResponse[] = [
  {
    id: 1,
    name: 'API de pagos',
    type: 'API',
    owner: 'Equipo de pagos',
    environment: 'PROD',
    status: 'ACTIVE',
    internetExposed: true,
    provider: { id: 1, name: 'HostingSur S.L.' },
    createdAt: '2026-11-11T16:47:35Z',
    updatedAt: '2026-11-11T16:47:35Z',
  },
  {
    id: 2,
    name: 'Servidor web',
    type: 'SERVIDOR',
    owner: 'Sistemas',
    environment: 'PROD',
    status: 'ACTIVE',
    internetExposed: true,
    provider: { id: 1, name: 'HostingSur S.L.' },
    createdAt: '2026-11-11T17:51:23Z',
    updatedAt: '2026-11-11T17:51:23Z',
  },
  {
    id: 3,
    name: 'BD Clientes Core',
    type: 'BASE_DATOS',
    owner: 'Equipo Datos',
    environment: 'PROD',
    status: 'ACTIVE',
    internetExposed: false,
    provider: null,
    createdAt: '2026-11-12T09:10:00Z',
    updatedAt: '2026-11-12T09:10:00Z',
  },
  {
    id: 4,
    name: 'Portal Empleados Pre',
    type: 'APLICACION',
    owner: 'Desarrollo Interno',
    environment: 'PRE',
    status: 'INACTIVE',
    internetExposed: false,
    provider: null,
    createdAt: '2026-11-12T10:00:00Z',
    updatedAt: '2026-11-12T10:30:00Z',
  },
];

export const assetService = {
  getAll: async (filters: AssetFilters): Promise<AssetPage> => {
    if (!USE_MOCK) {
      const params = Object.fromEntries(
        Object.entries(filters).filter(([_, v]) => v !== '' && v !== undefined)
      );
      const { data } = await api.get<AssetPage>('/api/assets', { params });
      return data;
    }

    let filtered = [...mockAssets];
    if (filters.search) {
      filtered = filtered.filter((a) =>
        a.name.toLowerCase().includes(filters.search!.toLowerCase())
      );
    }
    if (filters.type) {
      filtered = filtered.filter((a) => a.type === filters.type);
    }
    if (filters.environment) {
      filtered = filtered.filter((a) => a.environment === filters.environment);
    }
    if (filters.status) {
      filtered = filtered.filter((a) => a.status === filters.status);
    }

    const page = filters.page || 0;
    const size = filters.size || 10;
    const totalElements = filtered.length;
    const totalPages = Math.max(1, Math.ceil(totalElements / size));
    const content = filtered.slice(page * size, page * size + size);

    return Promise.resolve({ page, size, totalElements, totalPages, content });
  },

  create: async (asset: AssetRequest): Promise<AssetResponse> => {
    if (!USE_MOCK) {
      const { data } = await api.post<AssetResponse>('/api/assets', asset);
      return data;
    }

    const exists = mockAssets.some(
      (a) => a.name.toLowerCase() === asset.name.trim().toLowerCase()
    );
    if (exists) {
      return Promise.reject({
        response: { status: 409, data: { message: 'Ya existe un activo con ese nombre' } },
      });
    }

    const newAsset: AssetResponse = {
      id: mockAssets.length + 1,
      name: asset.name,
      type: asset.type,
      owner: asset.owner,
      environment: asset.environment,
      status: 'ACTIVE',
      internetExposed: asset.internetExposed,
      provider: asset.providerId ? { id: asset.providerId, name: 'HostingSur S.L.' } : null,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    };
    mockAssets = [newAsset, ...mockAssets];
    return Promise.resolve(newAsset);
  },

  update: async (id: number, asset: AssetRequest): Promise<AssetResponse> => {
    if (!USE_MOCK) {
      const { data } = await api.put<AssetResponse>(`/api/assets/${id}`, asset);
      return data;
    }

    const exists = mockAssets.some(
      (a) => a.id !== id && a.name.toLowerCase() === asset.name.trim().toLowerCase()
    );
    if (exists) {
      return Promise.reject({
        response: { status: 409, data: { message: 'Ya existe un activo con ese nombre' } },
      });
    }

    let updatedItem!: AssetResponse;
    mockAssets = mockAssets.map((a) => {
      if (a.id === id) {
        updatedItem = {
          ...a,
          name: asset.name,
          type: asset.type,
          owner: asset.owner,
          environment: asset.environment,
          internetExposed: asset.internetExposed,
          provider: asset.providerId ? { id: asset.providerId, name: 'HostingSur S.L.' } : null,
          updatedAt: new Date().toISOString(),
        };
        return updatedItem;
      }
      return a;
    });
    return Promise.resolve(updatedItem);
  },

  changeStatus: async (id: number, status: AssetStatus): Promise<AssetResponse> => {
    if (!USE_MOCK) {
      const { data } = await api.patch<AssetResponse>(`/api/assets/${id}/status`, { status });
      return data;
    }

    let updatedItem!: AssetResponse;
    mockAssets = mockAssets.map((a) => {
      if (a.id === id) {
        updatedItem = { ...a, status, updatedAt: new Date().toISOString() };
        return updatedItem;
      }
      return a;
    });
    return Promise.resolve(updatedItem);
  },
};