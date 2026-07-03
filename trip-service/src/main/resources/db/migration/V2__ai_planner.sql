CREATE TABLE ai_planner_sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    trip_id UUID REFERENCES trips(id) ON DELETE SET NULL,
    provider VARCHAR(30) NOT NULL DEFAULT 'MOCK',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    raw_prompt TEXT,
    parsed_intent_json TEXT,
    share_token VARCHAR(64) UNIQUE,
    export_html TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE ai_planner_messages (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES ai_planner_sessions(id) ON DELETE CASCADE,
    role VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    metadata_json TEXT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE ai_recommendation_impressions (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES ai_planner_sessions(id) ON DELETE CASCADE,
    partner_id UUID,
    entity_type VARCHAR(30) NOT NULL,
    entity_id UUID NOT NULL,
    score DECIMAL(6,4),
    booked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE TABLE ai_prompt_analytics (
    id UUID PRIMARY KEY,
    destination VARCHAR(200),
    prompt_text TEXT,
    success BOOLEAN NOT NULL DEFAULT FALSE,
    user_id UUID,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

CREATE INDEX idx_ai_sessions_user ON ai_planner_sessions(user_id) WHERE deleted = FALSE;
CREATE INDEX idx_ai_sessions_share ON ai_planner_sessions(share_token) WHERE deleted = FALSE;
CREATE INDEX idx_ai_messages_session ON ai_planner_messages(session_id);
CREATE INDEX idx_ai_impressions_session ON ai_recommendation_impressions(session_id);
CREATE INDEX idx_ai_impressions_partner ON ai_recommendation_impressions(partner_id) WHERE deleted = FALSE;
CREATE INDEX idx_ai_analytics_destination ON ai_prompt_analytics(destination) WHERE deleted = FALSE;
