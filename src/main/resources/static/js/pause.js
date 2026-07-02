// Pause/resume composer mode and discarding a paused session.
//
// `discardPausedSession` resets the session UI; to avoid an import cycle with
// workflow.js, the reset callback is injected via setResetSessionUI().

import {state} from './state.js';
import {dom} from './dom.js';
import {setStatus} from './status.js';

let resetSessionUI = () => {
};

export function setResetSessionUI(fn) {
    resetSessionUI = fn;
}

export function enterPausedMode() {
    state.paused = true;
    setStatus('paused', 'PAUSED');
    dom.taskForm.classList.add('is-paused');
    dom.promptLabel.textContent = '> session paused — provide input to resume';
    dom.taskInput.placeholder = 'type your reply to resume session...';
    dom.taskInput.value = '';
    dom.taskInput.dispatchEvent(new Event('input'));
    dom.startBtn.textContent = 'SEND';
    dom.startBtn.disabled = false;
    dom.cancelBtn.disabled = false;
    dom.taskInput.focus();
}

export function leavePausedMode() {
    state.paused = false;
    dom.taskForm.classList.remove('is-paused');
    dom.promptLabel.textContent = '> task description';
    dom.taskInput.placeholder = 'describe the task...';
    dom.startBtn.textContent = 'EXECUTE';
    dom.taskInput.dispatchEvent(new Event('input'));
}

export function discardPausedSession() {
    leavePausedMode();
    resetSessionUI();
    setStatus('idle', 'IDLE');
    dom.cancelBtn.disabled = true;
    dom.startBtn.disabled = false;
}
