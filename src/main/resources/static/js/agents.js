// Agents sidebar: load, render, expand-on-click and tool chip descriptions.

import {state} from './state.js';
import {dom} from './dom.js';
import {escapeHtml} from './utils.js';

export async function loadAgents() {
    try {
        const res = await fetch('/agents', {headers: {Accept: 'application/json'}});
        if (!res.ok) throw new Error('HTTP ' + res.status);
        const agents = await res.json();
        renderAgents(agents);
    } catch (e) {
        dom.agentsList.innerHTML =
            `<li class="agents-empty">// failed to load agents: ${escapeHtml(e.message)}</li>`;
    }
}

function renderAgents(agents) {
    if (!Array.isArray(agents) || agents.length === 0) {
        dom.agentsList.innerHTML = '<li class="agents-empty">// none registered</li>';
        return;
    }
    dom.agentsList.innerHTML = '';
    for (const a of agents) {
        const li = document.createElement('li');
        li.className = 'agent-card';
        li.dataset.expanded = 'false';
        li.setAttribute('role', 'button');
        li.setAttribute('tabindex', '0');
        li.setAttribute('aria-expanded', 'false');

        const name = document.createElement('div');
        name.className = 'agent-name';
        const nameText = document.createElement('span');
        nameText.textContent = a.name || '';
        const chevron = document.createElement('span');
        chevron.className = 'agent-chevron';
        chevron.setAttribute('aria-hidden', 'true');
        chevron.textContent = '▸';
        name.appendChild(nameText);
        name.appendChild(chevron);

        const meta = document.createElement('div');
        meta.className = 'agent-meta';
        meta.textContent =
            'model: ' + (a.ai_model || '?') +
            ' · operations_limit: ' + (a.operations_limit ?? '?');

        const desc = document.createElement('div');
        desc.className = 'agent-desc';
        desc.textContent = a.short_description || '';

        const chips = document.createElement('div');
        chips.className = 'tool-chips';
        for (const t of (a.tool_names || [])) {
            const chip = document.createElement('span');
            chip.className = 'tool-chip';
            chip.textContent = t;
            chip.dataset.toolName = t;
            chip.setAttribute('aria-expanded', 'false');
            chip.setAttribute('role', 'button');
            chip.setAttribute('tabindex', '0');
            chip.addEventListener('click', onToolChipClick);
            chip.addEventListener('keydown', (e) => {
                if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    onToolChipClick.call(chip, e);
                }
            });
            chips.appendChild(chip);
        }

        li.appendChild(name);
        li.appendChild(meta);
        li.appendChild(desc);
        li.appendChild(chips);
        li.addEventListener('click', onAgentCardToggle);
        li.addEventListener('keydown', (e) => {
            if (e.key === 'Enter' || e.key === ' ') {
                if (e.target.closest('.tool-chip')) return;
                e.preventDefault();
                onAgentCardToggle.call(li, e);
            }
        });
        dom.agentsList.appendChild(li);
    }
}

function onAgentCardToggle(e) {
    if (e.target && e.target.closest && e.target.closest('.tool-chip')) return;
    const card = e.currentTarget || this;
    const open = card.dataset.expanded === 'true';
    card.dataset.expanded = open ? 'false' : 'true';
    card.setAttribute('aria-expanded', open ? 'false' : 'true');
}

function onToolChipClick(e) {
    if (e && typeof e.stopPropagation === 'function') e.stopPropagation();
    const chip = e.currentTarget || this;
    const card = chip.closest('.agent-card');
    if (!card) return;
    const toolName = chip.dataset.toolName;
    const wasOpen = chip.getAttribute('aria-expanded') === 'true';

    // Close any other open chip in the same card
    for (const otherChip of card.querySelectorAll('.tool-chip[aria-expanded="true"]')) {
        otherChip.setAttribute('aria-expanded', 'false');
    }
    const existingDesc = card.querySelector('.tool-desc');
    if (existingDesc) existingDesc.remove();

    if (wasOpen) return; // toggling off

    chip.setAttribute('aria-expanded', 'true');
    const descEl = document.createElement('div');
    descEl.className = 'tool-desc is-loading';
    descEl.textContent = '// loading...';
    card.appendChild(descEl);

    fetchToolDescription(toolName).then(text => {
        if (chip.getAttribute('aria-expanded') !== 'true') return;
        if (!card.contains(descEl)) return;
        if (text == null) {
            descEl.classList.remove('is-loading');
            descEl.classList.add('is-missing');
            descEl.textContent = '// no description available';
        } else {
            descEl.classList.remove('is-loading');
            descEl.textContent = text;
        }
    });
}

function fetchToolDescription(name) {
    if (state.toolDescriptions.has(name)) {
        return Promise.resolve(state.toolDescriptions.get(name));
    }
    if (state.toolFetchInflight.has(name)) {
        return state.toolFetchInflight.get(name);
    }
    const p = fetch('/tools/' + encodeURIComponent(name), {
        headers: {Accept: 'application/json'}
    }).then(res => {
        if (res.status === 404) return null;
        if (!res.ok) throw new Error('HTTP ' + res.status);
        return res.json().then(j => (j && typeof j.description === 'string') ? j.description : null);
    }).then(value => {
        state.toolDescriptions.set(name, value);
        state.toolFetchInflight.delete(name);
        return value;
    }).catch(e => {
        state.toolFetchInflight.delete(name);
        state.toolDescriptions.set(name, null);
        console.warn('tool fetch failed for', name, e);
        return null;
    });
    state.toolFetchInflight.set(name, p);
    return p;
}
