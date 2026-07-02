// Composer behaviour: auto-grow textarea, character counter, form submit wiring.

import {state} from './state.js';
import {dom} from './dom.js';
import {cancel, resumeSession, startWorkflow} from './workflow.js';

export function installComposerAutogrow() {
    const ta = dom.taskInput;
    if (!ta) return;
    const baseMin = 140; // matches CSS min-height for the textarea
    const grow = () => {
        ta.style.height = 'auto';
        const next = Math.max(baseMin, ta.scrollHeight + 2);
        ta.style.height = next + 'px';
    };
    ta.addEventListener('input', grow);
    // Recompute when paused-mode reset clears the value, etc.
    new MutationObserver(grow).observe(ta, {attributes: true, attributeFilter: ['placeholder']});
    // Initial sizing
    grow();
}

export function installCharCounter() {
    if (!dom.charCount) return;
    const update = () => {
        dom.charCount.textContent = String(dom.taskInput.value.length);
    };
    dom.taskInput.addEventListener('input', update);
    update();
}

export function wireForm() {
    dom.taskForm.addEventListener('submit', (e) => {
        e.preventDefault();
        const text = dom.taskInput.value.trim();
        if (!text) return;
        const wasPaused = state.paused;
        if (wasPaused && state.sessionId) {
            resumeSession(text);
        } else {
            startWorkflow(text);
        }
        dom.taskInput.value = '';
        dom.taskInput.dispatchEvent(new Event('input'));
    });
    dom.cancelBtn.addEventListener('click', cancel);
}
