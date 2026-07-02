// Cached DOM references resolved at module load. The index.html script tag is a
// module loaded with `defer`-equivalent timing, so the document is parsed already.

export const dom = {
    agentsList: document.getElementById('agents-list'),
    taskForm: document.getElementById('task-form'),
    taskInput: document.getElementById('task-input'),
    promptLabel: document.querySelector('label[for="task-input"]'),
    startBtn: document.getElementById('start-btn'),
    cancelBtn: document.getElementById('cancel-btn'),
    eventLog: document.getElementById('event-log'),
    sessionTimer: document.getElementById('session-timer'),
    tokenStats: document.getElementById('token-stats'),
    statusLed: document.getElementById('status-led'),
    statusLedText: document.querySelector('#status-led .led-text'),
    eventFilters: document.getElementById('event-filters'),
    filtersSection: document.querySelector('.filters-section'),
    filtersToggle: document.getElementById('filters-toggle'),
    charCount: document.getElementById('char-count'),
    transportLog: document.getElementById('transport-log'),
    transportToggle: document.getElementById('transport-toggle'),
    transportPeek: document.getElementById('transport-peek'),
    transportDot: document.getElementById('transport-dot'),
    transportList: document.getElementById('transport-list'),
    planPanel: document.getElementById('plan-panel'),
    planSteps: document.getElementById('plan-steps'),
    planByline: document.getElementById('plan-byline'),
    planProgressText: document.getElementById('plan-progress-text'),
    planProgressBar: document.getElementById('plan-progress-bar'),
    planUpdated: document.getElementById('plan-updated'),
    muteBtn: document.getElementById('mute-btn')
};
