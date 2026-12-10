export type AssetType = 'SERVIDOR' | 'API' | 'BASE_DATOS' | 'APLICACION' | 'OTRO';
export type Environment = 'PROD' | 'PRE' | 'DEV';
export type AssetStatus = 'ACTIVE' | 'INACTIVE';

export interface ProviderSummary {
  id: number;
  name: string;
}

export interface AssetResponse {
  id: number;
  name: string;
  type: AssetType;
  owner: string;
  environment: Environment;
  status: AssetStatus;
  internetExposed: boolean;
  provider: ProviderSummary | null;
  createdAt: string;
  updatedAt: string;
}

export interface AssetRequest {
  name: string;
  type: AssetType;
  owner: string;
  environment: Environment;
  internetExposed: boolean;
  providerId?: number | null;
}

export interface AssetPage {
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  content: AssetResponse[];
}