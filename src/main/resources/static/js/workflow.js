// Workflow lifecycle: start, resume, cancel, and full session-UI reset.

import {state} from './state.js';
import {dom} from './dom.js';
import {setStatus} from './status.js';
import {startTimer, stopTimer} from './timer.js';
import {renderTokens} from './tokens.js';
import {renderPlan} from './plan.js';
import {discardPausedSession, enterPausedMode, leavePausedMode, setResetSessionUI} from './pause.js';
import {appendLocal, clearTransportError} from './transport.js';
import {parseSseStream} from './sse.js';
import {dispatchEvent} from './events.js';

async function consumeSseStream(res) {
    for await (const evt of parseSseStream(res.body)) {
        dispatchEvent(evt);
    }
}

export async function startWorkflow(text) {
    resetSessionUI();
    state.controller = new AbortController();
    setStatus('active', 'ACTIVE');
    startTimer();
    dom.startBtn.disabled = true;
    dom.cancelBtn.disabled = false;
    appendLocal('// connecting to /workflow/stream ...');

    let aborted = false;
    try {
        const res = await fetch('/workflow/stream', {
            method: 'POST',
            headers: {'Content-Type': 'text/plain', 'Accept': 'text/event-stream'},
            body: text,
            signal: state.controller.signal
        });

        if (!res.ok) {
            const errText = await res.text().catch(() => '');
            throw new Error(`HTTP ${res.status}${errText ? ' — ' + errText : ''}`);
        }

        appendLocal('// stream open');
        await consumeSseStream(res);
        if (!state.paused) {
            setStatus('done', 'DONE');
        }
        appendLocal('// stream closed');
    } catch (e) {
        if (e.name === 'AbortError') {
            aborted = true;
            appendLocal('// session aborted by user');
        } else {
            setStatus('error', 'ERROR');
            appendLocal('// transport error: ' + (e.message || e));
        }
    } finally {
        stopTimer();
        state.controller = null;
        if (!state.paused) {
            if (aborted && state.sessionId) {
                enterPausedMode();
            } else {
                dom.startBtn.disabled = false;
                dom.cancelBtn.disabled = true;
            }
        }
    }
}

export async function resumeSession(userInput) {
    leavePausedMode();
    state.controller = new AbortController();
    setStatus('active', 'ACTIVE');
    startTimer();
    dom.startBtn.disabled = true;
    dom.cancelBtn.disabled = false;
    appendLocal('// resuming session ' + state.sessionId + ' ...');

    try {
        const res = await fetch('/workflow/' + encodeURIComponent(state.sessionId) + '/continue', {
            method: 'POST',
            headers: {'Content-Type': 'application/json', 'Accept': 'text/event-stream'},
            body: JSON.stringify({userInput}),
            signal: state.controller.signal
        });

        if (!res.ok) {
            const errText = await res.text().catch(() => '');
            throw new Error(`HTTP ${res.status}${errText ? ' — ' + errText : ''}`);
        }

        appendLocal('// stream open');
        await consumeSseStream(res);
        if (!state.paused) {
            setStatus('done', 'DONE');
        }
        appendLocal('// stream closed');
    } catch (e) {
        if (e.name === 'AbortError') {
            appendLocal('// session aborted by user');
            if (state.sessionId) {
                enterPausedMode();

            }
        } else {
            setStatus('error', 'ERROR');
            leavePausedMode();
            appendLocal('// transport error: ' + (e.message || e));
        }
    } finally {
        stopTimer();
        if (!state.paused) {
            dom.startBtn.disabled = false;
            dom.cancelBtn.disabled = true;
        }
        state.controller = null;
    }
}

export function cancel() {
    if (state.paused && !state.controller) {
        discardPausedSession();
        return;
    }
    if (state.controller) {
        state.controller.abort();
    }
}

export function resetSessionUI() {
    dom.eventLog.innerHTML = '';
    state.instances.clear();
    state.pendingSubagentSlots.length = 0;
    state.subagentCardByCallId.clear();
    state.sessionId = null;
    state.tokens = {prompt: 0, completion: 0, total: 0, calls: 0};
    renderTokens();
    leavePausedMode();
    // Reset transport drawer
    if (dom.transportList) dom.transportList.innerHTML = '';
    if (dom.transportPeek) {
        dom.transportPeek.textContent = '// idle';
        dom.transportPeek.classList.remove('is-error');
    }
    clearTransportError();
    state.plan = null;
    state.planActiveInstanceId = null;
    state.planLastUpdatedAt = 0;
    renderPlan();
}

// Break the pause <-> workflow import cycle: pause.js calls resetSessionUI
// during `discardPausedSession`, and that function lives here. We inject it
// at module-load time so callers don't reach back into a half-loaded module.
setResetSessionUI(resetSessionUI);
