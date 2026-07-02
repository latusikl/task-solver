// Transport log drawer: local status messages and the collapsible drawer toggle.

import {dom} from './dom.js';
import {formatTimestamp} from './utils.js';

export function appendLocal(message) {
    const text = String(message == null ? '' : message);
    const isError = /\b(error|failed|aborted)\b/i.test(text);

    const li = document.createElement('li');
    li.className = 'transport-line' + (isError ? ' is-error' : '');

    const timeEl = document.createElement('span');
    timeEl.className = 'transport-line__time';
    timeEl.textContent = formatTimestamp(new Date());

    const msgEl = document.createElement('span');
    msgEl.className = 'transport-line__msg';
    msgEl.textContent = text;

    li.appendChild(timeEl);
    li.appendChild(msgEl);

    if (dom.transportList) {
        // newest first; column-reverse keeps the latest visually at top
        dom.transportList.appendChild(li);
    }
    if (dom.transportPeek) {
        dom.transportPeek.textContent = text;
        dom.transportPeek.classList.toggle('is-error', isError);
    }
    if (isError && dom.transportDot) {
        dom.transportDot.dataset.state = 'error';
    }
}

export function clearTransportError() {
    if (dom.transportDot) dom.transportDot.dataset.state = 'idle';
}

export function installTransportDrawerToggle() {
    const drawer = dom.transportLog;
    const toggle = dom.transportToggle;
    if (!drawer || !toggle) return;

    const KEY = 'cmdCenter.transportOpen';
    const stored = (() => {
        try {
            return localStorage.getItem(KEY);
        } catch (_) {
            return null;
        }
    })();
    const startOpen = stored === '1';
    applyDrawerState(startOpen);

    toggle.addEventListener('click', () => {
        const open = drawer.dataset.collapsed === 'true';
        applyDrawerState(open);
        try {
            localStorage.setItem(KEY, open ? '1' : '0');
        } catch (_) {
        }
        if (open) clearTransportError();
    });

    function applyDrawerState(open) {
        drawer.dataset.collapsed = open ? 'false' : 'true';
        toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
    }
}
