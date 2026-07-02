CREATE SCHEMA IF NOT EXISTS operator;

CREATE TABLE IF NOT EXISTS operator.sessions
(
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    state      VARCHAR(50) NOT NULL,
    created_at TIMESTAMP   NOT NULL
);

CREATE TABLE IF NOT EXISTS operator.agents
(
    id                UUID PRIMARY KEY,
    name              VARCHAR(255)  NOT NULL UNIQUE,
    short_description VARCHAR(1000) NOT NULL,
    system_prompt     TEXT          NOT NULL,
    tool_names        TEXT[]        NOT NULL,
    ai_model          VARCHAR(255)  NOT NULL,
    operations_limit  INTEGER       NOT NULL,
    subagent_allowed  BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMP     NOT NULL
);

CREATE UNIQUE INDEX IF NOT EXISTS agents_name_idx ON operator.agents (name);

CREATE TABLE IF NOT EXISTS operator.agent_instances
(
    id                 UUID PRIMARY KEY      DEFAULT gen_random_uuid(),
    session_id         UUID         NOT NULL,
    agent_id           UUID         NOT NULL,
    agent_name         VARCHAR(255) NOT NULL,
    state              VARCHAR(50)  NOT NULL,
    system_prompt      TEXT         NOT NULL,
    tool_calls_counter INTEGER               DEFAULT 0,
    finish_reason      TEXT,
    is_orchestrator    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at         TIMESTAMP    NOT NULL,
    updated_at         TIMESTAMP    NOT NULL,
    CONSTRAINT fk_session FOREIGN KEY (session_id) REFERENCES operator.sessions (id) ON DELETE CASCADE,
    CONSTRAINT fk_agent FOREIGN KEY (agent_id) REFERENCES operator.agents (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS agent_instances_session_id_idx ON operator.agent_instances (session_id);
CREATE INDEX IF NOT EXISTS agent_instances_agent_id_idx ON operator.agent_instances (agent_id);
CREATE UNIQUE INDEX IF NOT EXISTS agent_instances_session_orchestrator_idx ON operator.agent_instances (session_id) WHERE is_orchestrator = TRUE;

CREATE TABLE IF NOT EXISTS operator.messages
(
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id        UUID      NOT NULL,
    agent_instance_id UUID      NOT NULL,
    content           JSON      NOT NULL,
    created_at        TIMESTAMP NOT NULL,
    CONSTRAINT fk_message_session FOREIGN KEY (session_id) REFERENCES operator.sessions (id) ON DELETE CASCADE,
    CONSTRAINT fk_message_agent_instance FOREIGN KEY (agent_instance_id) REFERENCES operator.agent_instances (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS messages_sessionId_idx ON operator.messages (session_id);
CREATE INDEX IF NOT EXISTS messages_agentInstanceId_idx ON operator.messages (agent_instance_id);
CREATE INDEX IF NOT EXISTS messages_session_agentInstanceId_idx ON operator.messages (session_id, agent_instance_id);

CREATE TABLE IF NOT EXISTS operator.plans
(
    agent_instance_id UUID PRIMARY KEY,
    steps             JSON      NOT NULL,
    current_step      INTEGER   NOT NULL DEFAULT 0,
    step_count        INTEGER   NOT NULL DEFAULT 0,
    created_at        TIMESTAMP NOT NULL,
    updated_at        TIMESTAMP NOT NULL,
    CONSTRAINT fk_plan_agent_instance FOREIGN KEY (agent_instance_id) REFERENCES operator.agent_instances (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS operator.session_token_statistics
(
    session_id          UUID PRIMARY KEY,
    total_input_tokens  INTEGER DEFAULT 0,
    total_output_tokens INTEGER DEFAULT 0,
    total_tokens        INTEGER DEFAULT 0,
    api_call_count      INTEGER DEFAULT 0,
    created_at          TIMESTAMP NOT NULL,
    updated_at          TIMESTAMP NOT NULL,
    CONSTRAINT fk_session FOREIGN KEY (session_id) REFERENCES operator.sessions (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS operator.prompt_enrichers
(
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name       VARCHAR(255) NOT NULL UNIQUE,
    content    TEXT         NOT NULL,
    created_at TIMESTAMP    NOT NULL,
    updated_at TIMESTAMP    NOT NULL
);

CREATE TABLE IF NOT EXISTS operator.agent_enrichers
(
    agent_id    UUID    NOT NULL,
    enricher_id UUID    NOT NULL,
    load_order  INTEGER NOT NULL,
    PRIMARY KEY (agent_id, enricher_id),
    CONSTRAINT fk_ae_agent FOREIGN KEY (agent_id) REFERENCES operator.agents (id) ON DELETE CASCADE,
    CONSTRAINT fk_ae_enricher FOREIGN KEY (enricher_id) REFERENCES operator.prompt_enrichers (id) ON DELETE RESTRICT
);
