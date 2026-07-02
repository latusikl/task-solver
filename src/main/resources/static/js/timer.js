// Session elapsed-time HUD ticker.

import {state} from './state.js';
import {dom} from './dom.js';

export function startTimer() {
    state.startedAt = Date.now();
    if (state.timerHandle) clearInterval(state.timerHandle);
    state.timerHandle = setInterval(updateTimer, 250);
    updateTimer();
}

export function stopTimer() {
    if (state.timerHandle) {
        clearInterval(state.timerHandle);
        state.timerHandle = null;
    }
}

function updateTimer() {
    const elapsed = Date.now() - state.startedAt;
    const totalSec = Math.floor(elapsed / 1000);
    const m = Math.floor(totalSec / 60);
    const s = totalSec % 60;
    dom.sessionTimer.textContent =
        String(m).padStart(2, '0') + ':' + String(s).padStart(2, '0');
}
