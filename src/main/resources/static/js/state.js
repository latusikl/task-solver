// Mutable, app-wide session state shared between modules.

export const state = {
    controller: null,
    sessionId: null,
    paused: false,
    startedAt: 0,
    timerHandle: null,
    instances: new Map(),
    tokens: {prompt: 0, completion: 0, total: 0, calls: 0},
    hidden: new Set(),
    toolDescriptions: new Map(),
    toolFetchInflight: new Map(),
    agentNameCache: new Map(),
    agentNameInflight: new Map(),
    pendingSubagentSlots: [],
    subagentCardByCallId: new Map(),
    plan: null,
    planActiveInstanceId: null,
    planLastUpdatedAt: 0,
    muted: false,
    audioQueue: [],
    audioPlaying: false
};
