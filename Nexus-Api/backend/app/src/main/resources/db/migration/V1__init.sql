CREATE TABLE organizations (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    slug VARCHAR(120) NOT NULL UNIQUE,
    domain VARCHAR(180),
    plan VARCHAR(40),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE users (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    email VARCHAR(190) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    role VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_users_org ON users(organization_id);

CREATE TABLE oauth_clients (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    client_id VARCHAR(80) NOT NULL UNIQUE,
    client_secret_hash VARCHAR(255) NOT NULL,
    scopes VARCHAR(255) NOT NULL,
    enabled BOOLEAN NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE teams (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE team_members (
    id UUID PRIMARY KEY,
    team_id UUID NOT NULL REFERENCES teams(id),
    user_id UUID NOT NULL REFERENCES users(id),
    team_role VARCHAR(40) NOT NULL,
    joined_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_team_member UNIQUE (team_id, user_id)
);

CREATE TABLE projects (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    team_id UUID REFERENCES teams(id),
    name VARCHAR(120) NOT NULL,
    description VARCHAR(500),
    environment VARCHAR(30) NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE apis (
    id UUID PRIMARY KEY,
    provider_organization_id UUID NOT NULL REFERENCES organizations(id),
    slug VARCHAR(120) NOT NULL UNIQUE,
    name VARCHAR(160) NOT NULL,
    category VARCHAR(100),
    description TEXT,
    documentation TEXT,
    visibility VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_apis_provider ON apis(provider_organization_id);
CREATE INDEX idx_apis_status ON apis(status);

CREATE TABLE api_versions (
    id UUID PRIMARY KEY,
    api_id UUID NOT NULL REFERENCES apis(id),
    version VARCHAR(30) NOT NULL,
    base_path VARCHAR(180) NOT NULL,
    open_api_spec TEXT,
    changelog VARCHAR(500),
    status VARCHAR(20) NOT NULL,
    published_at TIMESTAMP(6) WITH TIME ZONE,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_api_version UNIQUE (api_id, version)
);

CREATE TABLE api_plans (
    id UUID PRIMARY KEY,
    api_version_id UUID NOT NULL REFERENCES api_versions(id),
    name VARCHAR(80) NOT NULL,
    description VARCHAR(500),
    rate_limit INTEGER NOT NULL,
    quota_per_month INTEGER NOT NULL,
    price_cents BIGINT NOT NULL,
      billing_interval VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE subscriptions (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    api_version_id UUID NOT NULL REFERENCES api_versions(id),
    plan_id UUID NOT NULL REFERENCES api_plans(id),
    status VARCHAR(20) NOT NULL,
    approved_by UUID REFERENCES users(id),
    requested_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    approved_at TIMESTAMP(6) WITH TIME ZONE,
    expires_at TIMESTAMP(6) WITH TIME ZONE,
    cancelled_at TIMESTAMP(6) WITH TIME ZONE,
    rejection_reason VARCHAR(500)
);
CREATE INDEX idx_subscriptions_org ON subscriptions(organization_id);
CREATE INDEX idx_subscriptions_status ON subscriptions(status);

CREATE TABLE api_keys (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    subscription_id UUID REFERENCES subscriptions(id),
    name VARCHAR(120) NOT NULL,
    key_prefix VARCHAR(40) NOT NULL,
    key_hash VARCHAR(128) NOT NULL UNIQUE,
    last_four VARCHAR(8) NOT NULL,
    signing_secret_hash VARCHAR(128),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP(6) WITH TIME ZONE,
    last_used_at TIMESTAMP(6) WITH TIME ZONE,
    revoked_at TIMESTAMP(6) WITH TIME ZONE,
    rotated_from UUID REFERENCES api_keys(id)
);
CREATE INDEX idx_api_keys_org ON api_keys(organization_id);

CREATE TABLE api_routes (
    id UUID PRIMARY KEY,
    api_version_id UUID NOT NULL REFERENCES api_versions(id),
    name VARCHAR(120) NOT NULL,
    path VARCHAR(255) NOT NULL,
    methods VARCHAR(120) NOT NULL,
    target_url VARCHAR(500) NOT NULL,
    canary_url VARCHAR(500),
    canary_weight INTEGER NOT NULL,
    auth_type VARCHAR(30) NOT NULL,
    rate_limit INTEGER NOT NULL,
    required_query_params VARCHAR(255),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_routes_status ON api_routes(status);

CREATE TABLE api_request_logs (
    id UUID PRIMARY KEY,
    organization_id UUID,
    api_id UUID,
    api_version_id UUID,
    subscription_id UUID,
    api_key_id UUID,
    method VARCHAR(16) NOT NULL,
    path VARCHAR(500) NOT NULL,
    status_code INTEGER NOT NULL,
    latency_ms BIGINT NOT NULL,
    success BOOLEAN NOT NULL,
    error_message VARCHAR(500),
    client_ip VARCHAR(80),
    user_agent VARCHAR(255),
    timestamp TIMESTAMP(6) WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_logs_timestamp ON api_request_logs(timestamp);
CREATE INDEX idx_logs_api_timestamp ON api_request_logs(api_id, timestamp);
CREATE INDEX idx_logs_org_timestamp ON api_request_logs(organization_id, timestamp);

CREATE TABLE test_runs (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    user_id UUID,
    api_version_id UUID,
    method VARCHAR(16) NOT NULL,
    path VARCHAR(500) NOT NULL,
    headers_json TEXT,
    request_body TEXT,
    expected_status INTEGER,
    expected_body_contains VARCHAR(255),
    actual_status INTEGER,
    response_body TEXT,
    validation_message TEXT,
    latency_ms BIGINT,
    result VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY,
    actor_id UUID,
    actor_email VARCHAR(190),
    action VARCHAR(120) NOT NULL,
    resource_type VARCHAR(80) NOT NULL,
    resource_id VARCHAR(80),
    details TEXT,
    timestamp TIMESTAMP(6) WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_audit_timestamp ON audit_logs(timestamp);
