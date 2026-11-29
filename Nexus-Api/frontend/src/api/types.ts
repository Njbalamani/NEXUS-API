export interface User {
  id: string;
  organizationId: string;
  email: string;
  fullName: string;
  role: string;
  status: string;
  createdAt: string;
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string | null;
  tokenType: string;
  expiresIn: number;
  scope: string | null;
  email: string;
  role: string;
}

export interface ApiItem {
  id: string;
  name: string;
  slug: string;
  description: string | null;
  category: string | null;
  visibility: string;
  status: string;
  providerOrganizationId: string;
  providerOrganizationName: string;
  versionCount: number;
  createdAt: string;
}

export interface ApiVersion {
  id: string;
  apiId: string;
  version: string;
  basePath: string;
  status: string;
  changelog: string | null;
  publishedAt: string | null;
  createdAt: string;
  endpointCount: number;
}

export interface Endpoint {
  method: string;
  path: string;
  summary: string | null;
}

export interface Plan {
  id: string;
  apiVersionId: string;
  name: string;
  description: string | null;
  rateLimit: number;
  quotaPerMonth: number;
  priceCents: number;
  interval: string;
}

export interface Route {
  id: string;
  apiVersionId: string;
  name: string;
  path: string;
  methods: string;
  targetUrl: string;
  canaryUrl: string | null;
  canaryWeight: number;
  authType: string;
  rateLimit: number;
  requiredQueryParams: string | null;
  status: string;
}

export interface Subscription {
  id: string;
  organizationId: string;
  apiVersionId: string;
  apiName: string;
  version: string;
  planId: string;
  planName: string;
  status: string;
  requestedAt: string;
  approvedAt: string | null;
  expiresAt: string | null;
  rejectionReason: string | null;
}

export interface ApiKeyItem {
  id: string;
  name: string;
  keyPrefix: string;
  lastFour: string;
  key: string | null;
  signingSecret: string | null;
  status: string;
  subscriptionId: string | null;
  createdAt: string;
  expiresAt: string | null;
  lastUsedAt: string | null;
}

export interface Team {
  id: string;
  organizationId: string;
  name: string;
  description: string | null;
  createdAt: string;
}

export interface Project {
  id: string;
  organizationId: string;
  teamId: string | null;
  name: string;
  description: string | null;
  environment: string;
  createdAt: string;
}

export interface Summary {
  totalRequests: number;
  successfulRequests: number;
  failedRequests: number;
  errorRate: number;
  avgLatencyMs: number;
  p95LatencyMs: number;
  uniqueApis: number;
  from: string;
  to: string;
}

export interface TrendPoint {
  bucket: string;
  requests: number;
  errors: number;
  avgLatencyMs: number;
}

export interface EndpointPerformance {
  method: string;
  path: string;
  requests: number;
  errors: number;
  avgLatencyMs: number;
  p95LatencyMs: number;
}

export interface RecentRequest {
  id: string;
  apiId: string | null;
  method: string;
  path: string;
  statusCode: number;
  latencyMs: number;
  success: boolean;
  timestamp: string;
  organizationId: string | null;
}

export interface TestRun {
  id: string;
  apiVersionId: string;
  method: string;
  path: string;
  expectedStatus: number | null;
  actualStatus: number | null;
  responseBody: string | null;
  latencyMs: number;
  result: string;
  validationMessage: string | null;
  createdAt: string;
}

export interface HealthResult {
  apiVersionId: string;
  method: string;
  endpoint: string;
  statusCode: number | null;
  latencyMs: number;
  healthy: boolean;
  message: string | null;
}

export interface AuditLog {
  id: string;
  actorId: string | null;
  actorEmail: string | null;
  action: string;
  resourceType: string;
  resourceId: string | null;
  details: string | null;
  timestamp: string;
}

export interface Organization {
  id: string;
  name: string;
  slug: string;
  domain: string | null;
  plan: string | null;
  status: string;
  createdAt: string;
}

export interface PlatformSummary {
  organizations: number;
  users: number;
  apis: number;
  publishedApis: number;
  subscriptions: number;
  pendingSubscriptions: number;
  apiKeys: number;
  requestsLast24Hours: number;
  errorRateLast24Hours: number;
  generatedAt: string;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
