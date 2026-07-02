// Plan panel: apply PLAN_* events and render the steps + progress bar.

import {state} from './state.js';
import {dom} from './dom.js';

export function applyPlanEvent(type, agentInstanceId, payload) {
    if (type === 'PLAN_REMOVED') {
        const removedInstance = (payload && payload.agentInstanceId) || agentInstanceId;
        if (removedInstance && removedInstance === state.planActiveInstanceId) {
            state.plan = null;
            state.planActiveInstanceId = null;
            state.planLastUpdatedAt = 0;
            renderPlan();
        }
        return;
    }

    if (!payload || !Array.isArray(payload.steps)) return;

    const updatedAtMs = parsePlanUpdatedAt(payload.updatedAt);
    if (updatedAtMs && state.planLastUpdatedAt && updatedAtMs < state.planLastUpdatedAt
        && state.planActiveInstanceId !== agentInstanceId) {
        return;
    }

    state.plan = payload;
    state.planActiveInstanceId = agentInstanceId || (payload && payload.agentInstanceId) || null;
    state.planLastUpdatedAt = updatedAtMs || Date.now();
    renderPlan();
}

function parsePlanUpdatedAt(value) {
    if (!value) return 0;
    const ms = Date.parse(value);
    return Number.isFinite(ms) ? ms : 0;
}

export function renderPlan() {
    if (!dom.planPanel) return;
    const plan = state.plan;
    if (!plan || !Array.isArray(plan.steps) || plan.steps.length === 0) {
        dom.planPanel.dataset.state = 'empty';
        if (dom.planSteps) dom.planSteps.innerHTML = '';
        if (dom.planProgressBar) dom.planProgressBar.innerHTML = '';
        if (dom.planProgressText) dom.planProgressText.textContent = '';
        if (dom.planUpdated) dom.planUpdated.textContent = '';
        if (dom.planByline) {
            dom.planByline.textContent = '';
            dom.planByline.hidden = true;
        }
        return;
    }

    dom.planPanel.dataset.state = 'active';

    const byline = resolvePlanByline(state.planActiveInstanceId);
    if (dom.planByline) {
        if (byline) {
            dom.planByline.textContent = 'by ' + byline;
            dom.planByline.hidden = false;
        } else {
            dom.planByline.textContent = '';
            dom.planByline.hidden = true;
        }
    }

    const stepCount = plan.stepCount || plan.steps.length;
    const currentStep = plan.currentStep > 0 ? plan.currentStep : 0;
    if (dom.planProgressText) {
        const currentLabel = currentStep > 0 ? String(currentStep) : '—';
        dom.planProgressText.textContent = 'STEP ' + currentLabel + ' / ' + stepCount;
    }

    if (dom.planProgressBar) {
        dom.planProgressBar.innerHTML = '';
        for (const step of plan.steps) {
            const seg = document.createElement('span');
            seg.className = planSegmentClass(step.status);
            dom.planProgressBar.appendChild(seg);
        }
    }

    if (dom.planSteps) {
        dom.planSteps.innerHTML = '';
        for (const step of plan.steps) {
            dom.planSteps.appendChild(buildPlanStepNode(step));
        }
    }

    if (dom.planUpdated) {
        const ms = parsePlanUpdatedAt(plan.updatedAt) || state.planLastUpdatedAt;
        dom.planUpdated.textContent = ms ? 'last update ' + formatPlanTime(ms) : '';
    }
}

function buildPlanStepNode(step) {
    const li = document.createElement('li');
    const status = (step && step.status) || 'PENDING';
    li.className = 'plan-step plan-step--' + planStepModifier(status);

    const glyph = document.createElement('span');
    glyph.className = 'plan-step__glyph';
    glyph.setAttribute('aria-hidden', 'true');
    glyph.textContent = planStepGlyph(status);
    li.appendChild(glyph);

    const text = document.createElement('span');
    text.className = 'plan-step__text';
    text.textContent = (step && step.description) ? String(step.description) : '';
    li.appendChild(text);

    return li;
}

function planStepModifier(status) {
    switch (status) {
        case 'DONE':
            return 'done';
        case 'IN_PROGRESS':
            return 'current';
        default:
            return 'pending';
    }
}

function planStepGlyph(status) {
    switch (status) {
        case 'DONE':
            return '▪';
        case 'IN_PROGRESS':
            return '▸';
        default:
            return '▹';
    }
}

function planSegmentClass(status) {
    switch (status) {
        case 'DONE':
            return 'is-done';
        case 'IN_PROGRESS':
            return 'is-current';
        default:
            return 'is-pending';
    }
}

function resolvePlanByline(instanceId) {
    if (!instanceId) return null;
    const entry = state.instances.get(instanceId);
    if (entry && entry.nameEl && entry.nameEl.textContent) {
        const raw = entry.nameEl.textContent.trim();
        if (raw) return raw.toUpperCase();
    }
    const cached = state.agentNameCache && state.agentNameCache.get(instanceId);
    if (cached) return String(cached).toUpperCase();
    return null;
}

function formatPlanTime(ms) {
    const d = new Date(ms);
    const pad = (n) => (n < 10 ? '0' + n : '' + n);
    return pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds());
}
