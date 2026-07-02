// Agent-instance cards: header, body, subagent inline cards, agent-name resolution,
// and the generic event-row append helper used by dispatch.

import {state} from './state.js';
import {dom} from './dom.js';
import {EVENT_LABELS, ORCHESTRATOR_KEY} from './constants.js';
import {shortId} from './utils.js';
import {appendLocal} from './transport.js';
import {buildToolSection, markSectionEmpty, renderArgsSummary} from './tool-cards.js';

export function getOrCreateInstanceCard(agentInstanceId) {
    const key = agentInstanceId || ORCHESTRATOR_KEY;
    if (state.instances.has(key)) return state.instances.get(key);

    const isOrchestrator = (key === ORCHESTRATOR_KEY);

    // If a subagent slot is pending and this is a fresh, non-orchestrator instance ID,
    // attribute it to the slot and render inline inside the parent's instance body.
    if (!isOrchestrator && state.pendingSubagentSlots.length > 0) {
        const slot = state.pendingSubagentSlots.shift();
        return createInlineSubagentCard(agentInstanceId, slot);
    }

    const card = document.createElement('div');
    card.className = 'instance-card ' +
        (isOrchestrator ? 'is-orchestrator' : 'is-subagent');

    const header = document.createElement('div');
    header.className = 'instance-header';

    const titleEl = document.createElement('span');
    titleEl.className = 'instance-title';

    const toggle = document.createElement('span');
    toggle.className = 'instance-toggle';
    titleEl.appendChild(toggle);

    const nameEl = document.createElement('span');
    nameEl.className = 'instance-name';
    nameEl.textContent = isOrchestrator ? 'ORCHESTRATOR' : 'agt:' + shortId(agentInstanceId);
    titleEl.appendChild(nameEl);

    const idEl = document.createElement('span');
    idEl.className = 'instance-id';
    if (!isOrchestrator) {
        idEl.textContent = '· ' + shortId(agentInstanceId);
        idEl.style.display = 'none';
    }
    titleEl.appendChild(idEl);

    const countEl = document.createElement('span');
    countEl.className = 'instance-count';
    countEl.textContent = '0 events';

    header.appendChild(titleEl);
    header.appendChild(countEl);
    header.addEventListener('click', () => card.classList.toggle('collapsed'));

    const body = document.createElement('div');
    body.className = 'instance-body';

    card.appendChild(header);
    card.appendChild(body);
    dom.eventLog.appendChild(card);

    const entry = {
        card, body, header, titleEl, nameEl, idEl,
        count: 0, countEl,
        toolCalls: new Map(),
        isNested: false
    };
    state.instances.set(key, entry);

    if (!isOrchestrator) {
        resolveAgentName(agentInstanceId, entry);
    }
    return entry;
}

export function createInlineSubagentCard(agentInstanceId, slot) {
    const card = document.createElement('div');
    card.className = 'instance-card is-subagent-inline';

    const header = document.createElement('div');
    header.className = 'instance-header';

    const titleEl = document.createElement('span');
    titleEl.className = 'instance-title';

    const toggle = document.createElement('span');
    toggle.className = 'instance-toggle';
    titleEl.appendChild(toggle);

    const nameEl = document.createElement('span');
    nameEl.className = 'instance-name';
    nameEl.textContent = slot.declaredAgentName || ('agt:' + shortId(agentInstanceId));
    titleEl.appendChild(nameEl);

    const idEl = document.createElement('span');
    idEl.className = 'instance-id';
    idEl.textContent = '· ' + shortId(agentInstanceId);
    titleEl.appendChild(idEl);

    const countEl = document.createElement('span');
    countEl.className = 'instance-count';
    countEl.textContent = '0 events';

    header.appendChild(titleEl);
    header.appendChild(countEl);
    header.addEventListener('click', () => card.classList.toggle('collapsed'));

    const inputSection = buildToolSection('INPUT');
    renderArgsSummary(inputSection, slot.input);
    inputSection.section.classList.add('is-subagent-io');

    const body = document.createElement('div');
    body.className = 'instance-body';

    const outputSection = buildToolSection('FINAL OUTPUT');
    markSectionEmpty(outputSection, '// awaiting result...');
    outputSection.section.classList.add('is-subagent-io');

    card.appendChild(header);
    card.appendChild(inputSection.section);
    card.appendChild(body);
    card.appendChild(outputSection.section);

    if (slot.anchor && slot.anchor.parentNode) {
        slot.anchor.replaceWith(card);
    } else {
        // Fallback: append to event log if anchor lost (shouldn't happen).
        dom.eventLog.appendChild(card);
    }

    const entry = {
        card,
        body,
        header,
        titleEl,
        nameEl,
        idEl,
        count: 0,
        countEl,
        toolCalls: new Map(),
        isNested: true,
        inputSection,
        outputSection,
        callId: slot.callId
    };
    state.instances.set(agentInstanceId, entry);
    if (slot.callId) {
        state.subagentCardByCallId.set(slot.callId, entry);
    }

    resolveAgentName(agentInstanceId, entry);
    return entry;
}

function resolveAgentName(agentInstanceId, entry) {
    if (state.agentNameCache.has(agentInstanceId)) {
        applyAgentName(entry, agentInstanceId, state.agentNameCache.get(agentInstanceId));
        return;
    }
    if (state.agentNameInflight.has(agentInstanceId)) {
        state.agentNameInflight.get(agentInstanceId)
            .then(name => applyAgentName(entry, agentInstanceId, name));
        return;
    }
    const p = fetch('/agent-instances/' + encodeURIComponent(agentInstanceId), {
        headers: {Accept: 'application/json'}
    }).then(res => {
        if (!res.ok) throw new Error('HTTP ' + res.status);
        return res.json();
    }).then(j => {
        const name = (j && typeof j.agent_name === 'string') ? j.agent_name : null;
        state.agentNameCache.set(agentInstanceId, name);
        state.agentNameInflight.delete(agentInstanceId);
        applyAgentName(entry, agentInstanceId, name);
        return name;
    }).catch(e => {
        state.agentNameInflight.delete(agentInstanceId);
        state.agentNameCache.set(agentInstanceId, null);
        appendLocal('// failed to resolve agent name for ' + shortId(agentInstanceId) + ': ' + (e.message || e));
        return null;
    });
    state.agentNameInflight.set(agentInstanceId, p);
}

function applyAgentName(entry, agentInstanceId, agentName) {
    if (!entry || !entry.nameEl) return;
    if (!agentName) return;
    entry.nameEl.textContent = agentName;
    if (entry.idEl) {
        entry.idEl.textContent = '· agt:' + shortId(agentInstanceId);
        entry.idEl.style.display = '';
    }
}

export function appendEvent(agentInstanceId, type, contentNode) {
    const inst = getOrCreateInstanceCard(agentInstanceId);
    const row = document.createElement('div');
    row.className = 'evt evt-' + type;
    row.dataset.type = type;
    if (agentInstanceId) row.dataset.instance = agentInstanceId;

    const label = document.createElement('span');
    label.className = 'evt-label';
    label.textContent = EVENT_LABELS[type] || type;

    const content = document.createElement('span');
    content.className = 'evt-content';
    if (contentNode instanceof Node) content.appendChild(contentNode);
    else content.textContent = String(contentNode == null ? '' : contentNode);

    row.appendChild(label);
    row.appendChild(content);
    inst.body.appendChild(row);

    bumpInstanceCount(inst);

    dom.eventLog.scrollTop = dom.eventLog.scrollHeight;
    return inst;
}

export function bumpInstanceCount(inst) {
    inst.count += 1;
    inst.countEl.textContent = inst.count + ' event' + (inst.count === 1 ? '' : 's');
}
