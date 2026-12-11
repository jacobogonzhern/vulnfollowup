import { api } from './api';
import type {
  ProviderResponse,
  ProviderRequest,
  ProviderReportResponse,
} from '../types/provider';

// Cambia a false cuando el backend (A12) esté levantado en https://localhost:8443
const USE_MOCK = true;

let mockProviders: ProviderResponse[] = [
  {
    id: 1,
    name: 'Cloud Iberia S.A.',
    service: 'Infraestructura cloud y clúster de APIs',
    criticality: 'ALTA',
    contractRef: 'CT-2026-001',
    contractEnd: '2027-12-31',
    nextReviewDate: '2027-03-15',
    contactName: 'Marta Navarro',
    contactEmail: 'seguridad@cloudiberia.example',
    active: true,
    flagged: true,
    flagReasons: ['Criticidad ALTA con vulnerabilidades CRITICA abiertas'],
    assets: [
      { id: 1, name: 'API de pagos', environment: 'PROD' },
      { id: 2, name: 'Servidor web', environment: 'PROD' },
    ],
  },
  {
    id: 2,
    name: 'DataVault Backup S.L.',
    service: 'Copias de seguridad gestionadas y custodia',
    criticality: 'MEDIA',
    contractRef: 'CT-2025-042',
    contractEnd: '2027-06-30',
    nextReviewDate: '2026-10-15',
    contactName: 'Carlos Ruiz',
    contactEmail: 'soporte@datavault.example',
    active: true,
    flagged: true,
    flagReasons: ['Fecha de próxima revisión vencida (2026-10-15)'],
    assets: [{ id: 3, name: 'BD Clientes Core', environment: 'PROD' }],
  },
  {
    id: 3,
    name: 'HostingSur S.L.',
    service: 'Alojamiento de portales internos',
    criticality: 'BAJA',
    contractRef: 'CT-2026-014',
    contractEnd: '2027-12-31',
    nextReviewDate: '2027-05-15',
    contactName: 'Laura Pérez',
    contactEmail: 'soporte@hostingsur.example',
    active: true,
    flagged: false,
    flagReasons: [],
    assets: [{ id: 4, name: 'Portal Empleados Pre', environment: 'PRE' }],
  },
];

const mockReportsByProvider: Record<number, ProviderReportResponse['pending']> = {
  1: [
    {
      id: 1,
      identifier: 'CVE-2021-44228',
      title: 'Log4Shell en el servidor de aplicaciones',
      status: 'ABIERTA',
      baseScore: 10.0,
      severity: 'CRITICA',
      priority: 'ALTA',
      targetDate: '2026-11-20',
      overdue: true,
      assets: [
        { id: 1, name: 'API de pagos', environment: 'PROD' },
        { id: 2, name: 'Servidor web', environment: 'PROD' },
      ],
    },
    {
      id: 5,
      identifier: 'VFU-0004',
      title: 'Exposición de versión de servidor en respuesta HTTP OPTIONS',
      status: 'ABIERTA',
      baseScore: 0.0,
      severity: 'NINGUNA',
      priority: 'MEDIA',
      targetDate: '2026-12-15',
      overdue: false,
      assets: [{ id: 1, name: 'API de pagos', environment: 'PROD' }],
    },
  ],
  2: [
    {
      id: 2,
      identifier: 'VFU-0001',
      title: 'Inyección SQL en consulta de movimientos históricos',
      status: 'PENDIENTE_REMEDIACION',
      baseScore: 8.6,
      severity: 'ALTA',
      priority: 'ALTA',
      targetDate: '2026-11-28',
      overdue: true,
      assets: [{ id: 3, name: 'BD Clientes Core', environment: 'PROD' }],
    },
  ],
  3: [],
};

function evaluateDoraFlags(provider: {
  id: number;
  criticality: ProviderResponse['criticality'];
  nextReviewDate?: string | null;
}): { flagged: boolean; flagReasons: string[] } {
  const reasons: string[] = [];
  const today = new Date().toISOString().slice(0, 10);
  const pending = mockReportsByProvider[provider.id] || [];

  const hasCriticalOpen = pending.some(
    (v) => v.severity === 'CRITICA' && v.status !== 'RESUELTA' && v.status !== 'CERRADA'
  );
  if (provider.criticality === 'ALTA' && hasCriticalOpen) {
    reasons.push('Criticidad ALTA con vulnerabilidades CRITICA abiertas');
  }
  if (provider.nextReviewDate && provider.nextReviewDate < today) {
    reasons.push(`Fecha de próxima revisión vencida (${provider.nextReviewDate})`);
  }

  return { flagged: reasons.length > 0, flagReasons: reasons };
}

export const providerService = {
  getAll: async (): Promise<ProviderResponse[]> => {
    if (!USE_MOCK) {
      const { data } = await api.get<ProviderResponse[] | { content: ProviderResponse[] }>('/providers');
      return Array.isArray(data) ? data : data.content;
    }
    return Promise.resolve(mockProviders.map((p) => ({ ...p })));
  },

  create: async (payload: ProviderRequest): Promise<ProviderResponse> => {
    if (!USE_MOCK) {
      const { data } = await api.post<ProviderResponse>('/providers', payload);
      return data;
    }

    const duplicated = mockProviders.some(
      (p) => p.name.trim().toLowerCase() === payload.name.trim().toLowerCase()
    );
    if (duplicated) {
      return Promise.reject({
        response: {
          status: 409,
          data: { message: `Ya existe un proveedor TIC con el nombre "${payload.name.trim()}".` },
        },
      });
    }

    const newId = mockProviders.length > 0 ? Math.max(...mockProviders.map((p) => p.id)) + 1 : 1;
    const { flagged, flagReasons } = evaluateDoraFlags({
      id: newId,
      criticality: payload.criticality,
      nextReviewDate: payload.nextReviewDate,
    });

    const created: ProviderResponse = {
      id: newId,
      name: payload.name.trim(),
      service: payload.service.trim(),
      criticality: payload.criticality,
      contractRef: payload.contractRef?.trim() || null,
      contractEnd: payload.contractEnd || null,
      nextReviewDate: payload.nextReviewDate || null,
      contactName: payload.contactName?.trim() || null,
      contactEmail: payload.contactEmail?.trim() || null,
      active: true,
      flagged,
      flagReasons,
      assets: [],
    };

    mockProviders = [...mockProviders, created];
    mockReportsByProvider[newId] = [];
    return Promise.resolve(created);
  },

  update: async (id: number, payload: ProviderRequest): Promise<ProviderResponse> => {
    if (!USE_MOCK) {
      const { data } = await api.put<ProviderResponse>(`/providers/${id}`, payload);
      return data;
    }

    const idx = mockProviders.findIndex((p) => p.id === id);
    if (idx === -1) {
      return Promise.reject({
        response: { status: 404, data: { message: 'Proveedor no encontrado.' } },
      });
    }

    const duplicated = mockProviders.some(
      (p) => p.id !== id && p.name.trim().toLowerCase() === payload.name.trim().toLowerCase()
    );
    if (duplicated) {
      return Promise.reject({
        response: {
          status: 409,
          data: { message: `Ya existe otro proveedor TIC con el nombre "${payload.name.trim()}".` },
        },
      });
    }

    const current = mockProviders[idx];
    const { flagged, flagReasons } = evaluateDoraFlags({
      id,
      criticality: payload.criticality,
      nextReviewDate: payload.nextReviewDate,
    });

    const updated: ProviderResponse = {
      ...current,
      name: payload.name.trim(),
      service: payload.service.trim(),
      criticality: payload.criticality,
      contractRef: payload.contractRef?.trim() || null,
      contractEnd: payload.contractEnd || null,
      nextReviewDate: payload.nextReviewDate || null,
      contactName: payload.contactName?.trim() || null,
      contactEmail: payload.contactEmail?.trim() || null,
      flagged,
      flagReasons,
    };

    mockProviders[idx] = updated;
    return Promise.resolve(updated);
  },

  getReport: async (id: number): Promise<ProviderReportResponse> => {
    if (!USE_MOCK) {
      const { data } = await api.get<ProviderReportResponse>(`/providers/${id}/report`);
      return data;
    }

    const provider = mockProviders.find((p) => p.id === id);
    if (!provider) {
      return Promise.reject({
        response: { status: 404, data: { message: 'Proveedor no encontrado.' } },
      });
    }

    const pending = [...(mockReportsByProvider[id] || [])].sort((a, b) => {
      const scoreDiff = (b.baseScore ?? -1) - (a.baseScore ?? -1);
      if (scoreDiff !== 0) return scoreDiff;
      return (a.targetDate || '9999-12-31').localeCompare(b.targetDate || '9999-12-31');
    });

    return Promise.resolve({
      provider: { ...provider },
      flagged: provider.flagged,
      flagReasons: [...provider.flagReasons],
      pending,
      generatedAt: new Date().toISOString(),
    });
  },
};