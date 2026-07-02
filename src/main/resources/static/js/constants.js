// Event type vocabulary and shared identifiers used across modules.

export const EVENT_TYPES = [
    'INFO', 'ERROR', 'USER_MSG', 'AGENT_MSG',
    'TOOL_MSG', 'TOOL_RESULT_MSG', 'RESULT_MSG', 'RESULT',
    'PAUSE_MSG', 'TOKEN_STATISTICS',
    'PLAN_CREATED', 'PLAN_UPDATED', 'PLAN_REMOVED',
    'PLAY_SOUND'
];

export const EVENT_LABELS = {
    INFO: '[INFO]',
    ERROR: '[ERR!]',
    USER_MSG: '> USER',
    AGENT_MSG: '<< AGENT',
    TOOL_MSG: '~ TOOL ⇐',
    TOOL_RESULT_MSG: '~ TOOL ⇒',
    RESULT_MSG: '[RESULT]',
    RESULT: '[RESULT]',
    PAUSE_MSG: '[PAUSE]'
};

export const ORCHESTRATOR_KEY = '__orchestrator__';
export const SUBAGENT_TOOL_NAME = 'subagent-delegate';
