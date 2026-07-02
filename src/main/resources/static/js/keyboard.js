// Global keyboard shortcuts: Ctrl+C to cancel, Ctrl+Enter to submit the form.

import {state} from './state.js';
import {dom} from './dom.js';
import {cancel} from './workflow.js';

export function installCtrlC() {
    document.addEventListener('keydown', (e) => {
        if (!(e.ctrlKey && (e.key === 'c' || e.key === 'C'))) return;
        const sel = window.getSelection();
        if (sel && sel.toString().length > 0) return;
        const t = e.target;
        if (t && (t.tagName === 'INPUT' || t.tagName === 'TEXTAREA')
            && t.selectionStart !== t.selectionEnd) return;
        if (!state.controller && !state.paused) return;
        e.preventDefault();
        cancel();
    });
}

export function installCtrlEnter() {
    dom.taskInput.addEventListener('keydown', (e) => {
        if (e.ctrlKey && e.key === 'Enter') {
            e.preventDefault();
            if (!dom.startBtn.disabled) dom.taskForm.requestSubmit();
        }
    });
}
