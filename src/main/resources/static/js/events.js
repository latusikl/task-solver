// Central SSE event dispatcher: routes each event type to the right module.

import {state} from './state.js';
import {dom} from './dom.js';
import {SUBAGENT_TOOL_NAME} from './constants.js';
import {safePretty, stringifyPayload} from './utils.js';
import {appendLocal} from './transport.js';
import {applyTokenStats} from './tokens.js';
import {enterPausedMode} from './pause.js';
import {appendEvent, bumpInstanceCount, createInlineSubagentCard, getOrCreateInstanceCard} from './instances.js';
import {isErrResponse, renderResultSummary, renderToolCard} from './tool-cards.js';
import {applyPlanEvent} from './plan.js';
import {enqueueAudio} from './audio.js';

export function dispatchEvent(evt) {
    const {type, agentInstanceId, payload} = evt;
    if (!type) return;

    if (type === 'TOKEN_STATISTICS') {
        applyTokenStats(payload);
        return;
    }

    if (type === 'SESSION_STARTED') {
        if (!state.sessionId) {
            state.sessionId = typeof payload === 'string' ? payload : String(payload == null ? '' : payload);
            appendLocal('// session id: ' + state.sessionId);
        }
        return;
    }

    switch (type) {
        case 'PAUSE_MSG': {
            state.paused = true;
            enterPausedMode();
            const pre = document.createElement('pre');
            pre.textContent = stringifyPayload(payload);
            appendEvent(agentInstanceId, type, pre);
            break;
        }
        case 'TOOL_MSG': {
            const callId = payload && payload.callId ? payload.callId : '';
            const toolName = payload && payload.toolName ? payload.toolName : '?';
            const args = payload && payload.arguments;
            const parent = getOrCreateInstanceCard(agentInstanceId);

            if (toolName === SUBAGENT_TOOL_NAME) {
                const declaredAgentName = (args && typeof args === 'object' && typeof args.agent_name === 'string')
                    ? args.agent_name : null;
                const inputValue = (args && typeof args === 'object' && 'input' in args)
                    ? args.input : args;
                const anchor = document.createElement('div');
                anchor.className = 'subagent-anchor';
                parent.body.appendChild(anchor);
                state.pendingSubagentSlots.push({
                    parentInstanceId: agentInstanceId,
                    callId,
                    declaredAgentName,
                    input: inputValue,
                    anchor
                });
                bumpInstanceCount(parent);
                dom.eventLog.scrollTop = dom.eventLog.scrollHeight;
                break;
            }

            renderToolCard(parent, callId, toolName, args);
            break;
        }
        case 'TOOL_RESULT_MSG': {
            const callId = payload && payload.callId ? payload.callId : '';
            const response = payload && payload.response;

            // 1. Subagent inline card already materialized (normal case).
            const inlineEntry = callId ? state.subagentCardByCallId.get(callId) : null;
            if (inlineEntry) {
                renderResultSummary(inlineEntry.outputSection, response);
                inlineEntry.outputSection.section.classList.toggle('is-err', isErrResponse(response));
                bumpInstanceCount(inlineEntry);
                dom.eventLog.scrollTop = dom.eventLog.scrollHeight;
                break;
            }

            // 2. Subagent slot still pending (no events emitted by the subagent).
            if (callId) {
                const slotIdx = state.pendingSubagentSlots.findIndex(s => s.callId === callId);
                if (slotIdx >= 0) {
                    const slot = state.pendingSubagentSlots.splice(slotIdx, 1)[0];
                    const syntheticInstanceId = 'unattributed-' + callId;
                    const entry = createInlineSubagentCard(syntheticInstanceId, slot);
                    const placeholder = document.createElement('div');
                    placeholder.className = 'evt evt-SLOT';
                    placeholder.innerHTML = '<span class="evt-label">slot</span><span class="evt-content">// no events emitted</span>';
                    entry.body.appendChild(placeholder);
                    renderResultSummary(entry.outputSection, response);
                    entry.outputSection.section.classList.toggle('is-err', isErrResponse(response));
                    dom.eventLog.scrollTop = dom.eventLog.scrollHeight;
                    break;
                }
            }

            // 3. Regular tool result: match against parent's toolCalls.
            const parent = getOrCreateInstanceCard(agentInstanceId);
            const cardEntry = callId ? parent.toolCalls.get(callId) : null;

            if (cardEntry) {
                renderResultSummary(cardEntry.resultSection, response);
                cardEntry.statusPill.dataset.status = isErrResponse(response) ? 'err' : 'ok';
                cardEntry.statusPill.textContent = isErrResponse(response) ? '✗' : '✓';
                bumpInstanceCount(parent);
                dom.eventLog.scrollTop = dom.eventLog.scrollHeight;
            } else {
                // Fallback: render a standalone tool card with only result populated.
                const fallback = renderToolCard(parent, callId, '?', null);
                renderResultSummary(fallback.resultSection, response);
                fallback.statusPill.dataset.status = isErrResponse(response) ? 'err' : 'ok';
                fallback.statusPill.textContent = isErrResponse(response) ? '✗' : '✓';
            }
            break;
        }
        case 'RESULT': {
            const pre = document.createElement('pre');
            pre.className = 'payload';
            pre.textContent = safePretty(payload);
            appendEvent(agentInstanceId, type, pre);
            break;
        }
        case 'AGENT_MSG':
        case 'USER_MSG': {
            const pre = document.createElement('pre');
            pre.textContent = stringifyPayload(payload);
            appendEvent(agentInstanceId, type, pre);
            break;
        }
        case 'PLAN_CREATED':
        case 'PLAN_UPDATED':
        case 'PLAN_REMOVED':
            applyPlanEvent(type, agentInstanceId, payload);
            break;
        case 'PLAY_SOUND':
            enqueueAudio(payload);
            break;
        default:
            appendEvent(agentInstanceId, type, stringifyPayload(payload));
    }
}
