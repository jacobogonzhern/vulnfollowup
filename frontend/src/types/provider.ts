import type { Severity, VulnerabilityStatus } from './vulnerability';

export type ProviderCriticality = 'ALTA' | 'MEDIA' | 'BAJA';
export type OperationalPriority = 'ALTA' | 'MEDIA' | 'BAJA';

export interface ProviderAssetSummary {
  id: number;
  name: string;
  environment: string;
}

export interface ProviderResponse {
  id: number;
  name: string;
  service: string;
  criticality: ProviderCriticality;
  contractRef?: string | null;
  contractEnd?: string | null;
  nextReviewDate?: string | null;
  contactName?: string | null;
  contactEmail?: string | null;
  active: boolean;
  flagged: boolean;
  flagReasons: string[];
  assets: ProviderAssetSummary[];
}

export interface ProviderRequest {
  name: string;
  service: string;
  criticality: ProviderCriticality;
  contractRef?: string | null;
  contractEnd?: string | null;
  nextReviewDate?: string | null;
  contactName?: string | null;
  contactEmail?: string | null;
}

export interface ProviderPendingVulnerability {
  id: number;
  identifier: string;
  title: string;
  status: VulnerabilityStatus;
  baseScore: number | null;
  severity: Severity | null;
  priority: OperationalPriority;
  targetDate: string | null;
  overdue: boolean;
  assets: ProviderAssetSummary[];
}

export interface ProviderReportResponse {
  provider: ProviderResponse;
  flagged: boolean;
  flagReasons: string[];
  pending: ProviderPendingVulnerability[];
  generatedAt: string;
}