// Token usage HUD: format and apply TOKEN_STATISTICS payloads.

import {state} from './state.js';
import {dom} from './dom.js';
import {fmtNum} from './utils.js';

export function renderTokens() {
    const t = state.tokens;
    dom.tokenStats.textContent =
        `prompt: ${fmtNum(t.prompt)} · completion: ${fmtNum(t.completion)} · total: ${fmtNum(t.total)} · calls: ${fmtNum(t.calls)}`;
}

export function applyTokenStats(payload) {
    if (!payload || typeof payload !== 'object') return;
    if (typeof payload.totalPromptTokens === 'number')
        state.tokens.prompt = payload.totalPromptTokens;
    if (typeof payload.totalCompletionTokens === 'number')
        state.tokens.completion = payload.totalCompletionTokens;
    if (typeof payload.totalTokens === 'number')
        state.tokens.total = payload.totalTokens;
    if (typeof payload.apiCallCount === 'number')
        state.tokens.calls = payload.apiCallCount;
    renderTokens();
}
