// Tool-call cards: header pill, args/result sections, expandable raw payload.

import {dom} from './dom.js';
import {safePretty, shortId, truncate} from './utils.js';
import {bumpInstanceCount} from './instances.js';

export function renderToolCard(parentInstance, callId, toolName, args) {
    const card = document.createElement('div');
    card.className = 'tool-card evt-TOOL_MSG';
    card.dataset.type = 'TOOL_MSG';
    card.dataset.callId = callId || '';

    const header = document.createElement('div');
    header.className = 'tool-card-header';

    const titleEl = document.createElement('span');
    titleEl.className = 'tool-card-title';
    titleEl.textContent = 'TOOL ·';
    header.appendChild(titleEl);

    const nameEl = document.createElement('span');
    nameEl.className = 'tool-card-name';
    nameEl.textContent = toolName || '?';
    header.appendChild(nameEl);

    const callIdEl = document.createElement('span');
    callIdEl.className = 'instance-id';
    callIdEl.textContent = '· ' + shortId(callId);
    header.appendChild(callIdEl);

    const statusPill = document.createElement('span');
    statusPill.className = 'tool-status-pill';
    statusPill.dataset.status = 'pending';
    statusPill.textContent = '…';
    header.appendChild(statusPill);

    const body = document.createElement('div');
    body.className = 'tool-card-body';

    const argsSection = buildToolSection('ARGS');
    renderArgsSummary(argsSection, args);
    body.appendChild(argsSection.section);

    const resultSection = buildToolSection('RESULT');
    markSectionEmpty(resultSection, '// awaiting result...');
    body.appendChild(resultSection.section);

    card.appendChild(header);
    card.appendChild(body);

    parentInstance.body.appendChild(card);

    const cardEntry = {
        card,
        statusPill,
        argsSection,
        resultSection,
        toolName,
        callId
    };
    if (callId) parentInstance.toolCalls.set(callId, cardEntry);
    bumpInstanceCount(parentInstance);

    dom.eventLog.scrollTop = dom.eventLog.scrollHeight;
    return cardEntry;
}

export function buildToolSection(labelText) {
    const section = document.createElement('div');
    section.className = 'tool-section';

    const label = document.createElement('span');
    label.className = 'tool-section-label';
    label.textContent = labelText;
    section.appendChild(label);

    const summary = document.createElement('div');
    summary.className = 'tool-section-summary';
    section.appendChild(summary);

    const expandBtn = document.createElement('button');
    expandBtn.type = 'button';
    expandBtn.className = 'tool-expand-btn';
    expandBtn.textContent = 'expand ▸';
    expandBtn.style.display = 'none';
    section.appendChild(expandBtn);

    const fullPre = document.createElement('pre');
    fullPre.className = 'tool-section-full';
    section.appendChild(fullPre);

    expandBtn.addEventListener('click', () => {
        const open = section.classList.toggle('is-open');
        expandBtn.textContent = open ? 'collapse ▾' : 'expand ▸';
    });

    return {section, summary, expandBtn, fullPre};
}

export function markSectionEmpty(sec, placeholder) {
    sec.section.classList.add('is-empty');
    sec.summary.textContent = '';
    const line = document.createElement('div');
    line.className = 'raw-line';
    line.textContent = placeholder;
    sec.summary.appendChild(line);
    sec.expandBtn.style.display = 'none';
}

export function renderArgsSummary(sec, args) {
    sec.section.classList.remove('is-empty');
    sec.summary.innerHTML = '';

    const fullText = safePretty(args);
    sec.fullPre.textContent = fullText;

    const isObj = args && typeof args === 'object' && !Array.isArray(args);

    if (isObj) {
        const keys = Object.keys(args);
        const shown = keys.slice(0, 3);
        for (const k of shown) {
            const line = document.createElement('div');
            line.className = 'kv-line';

            const keyEl = document.createElement('span');
            keyEl.className = 'kv-key';
            keyEl.textContent = k + ' =';

            const valEl = document.createElement('span');
            valEl.className = 'kv-value';
            const v = args[k];
            const str = (typeof v === 'string') ? v : safePretty(v);
            valEl.textContent = truncate(str.replace(/\s+/g, ' '), 80);

            line.appendChild(keyEl);
            line.appendChild(valEl);
            sec.summary.appendChild(line);
        }
        if (keys.length > shown.length) {
            const more = document.createElement('div');
            more.className = 'kv-more';
            more.textContent = '+ ' + (keys.length - shown.length) + ' more arg' + (keys.length - shown.length === 1 ? '' : 's');
            sec.summary.appendChild(more);
        }
    } else if (typeof args === 'string') {
        const line = document.createElement('div');
        line.className = 'raw-line';
        line.textContent = truncate(args.replace(/\s+/g, ' '), 160);
        sec.summary.appendChild(line);
    } else if (args == null) {
        markSectionEmpty(sec, '// no arguments');
        return;
    } else {
        const line = document.createElement('div');
        line.className = 'raw-line';
        line.textContent = truncate(safePretty(args), 160);
        sec.summary.appendChild(line);
    }

    if (fullText.length > 0) {
        sec.expandBtn.style.display = '';
    }
}

export function renderResultSummary(sec, response) {
    sec.section.classList.remove('is-empty');
    sec.summary.innerHTML = '';
    sec.summary.classList.toggle('is-err', isErrResponse(response));

    const fullText = safePretty(response);
    sec.fullPre.textContent = fullText;

    const status = isErrResponse(response) ? 'err' : 'ok';
    const length = fullText.length;
    const meta = document.createElement('div');
    meta.className = 'kv-line';
    const k = document.createElement('span');
    k.className = 'kv-key';
    k.textContent = status + ' ·';
    const v = document.createElement('span');
    v.className = 'kv-value';
    v.textContent = length + ' chars';
    meta.appendChild(k);
    meta.appendChild(v);
    sec.summary.appendChild(meta);

    const previewText = extractPreview(response);
    if (previewText) {
        const line = document.createElement('div');
        line.className = 'raw-line';
        line.textContent = truncate(previewText.replace(/\s+/g, ' '), 160);
        sec.summary.appendChild(line);
    }

    if (fullText.length > 0) {
        sec.expandBtn.style.display = '';
    }
}

export function isErrResponse(r) {
    if (r && typeof r === 'object' && typeof r.status === 'string') {
        return r.status.toLowerCase() === 'err' || r.status.toLowerCase() === 'error';
    }
    return false;
}

function extractPreview(r) {
    if (r == null) return '';
    if (typeof r === 'string') return r;
    if (typeof r === 'object') {
        if (typeof r.message === 'string') return r.message;
        if (typeof r.data === 'string') return r.data;
        if (typeof r.error === 'string') return r.error;
    }
    return safePretty(r);
}
