// Event filter checkboxes and the filters section collapse toggle.

import {state} from './state.js';
import {dom} from './dom.js';
import {EVENT_TYPES} from './constants.js';

export function buildFilterCheckboxes() {
    dom.eventFilters.innerHTML = '';
    for (const t of EVENT_TYPES) {
        if (t === 'TOKEN_STATISTICS') continue;
        const id = 'flt-' + t;
        const wrap = document.createElement('label');
        wrap.innerHTML = `
                <input type="checkbox" id="${id}" data-type="${t}" checked/>
                <span>${t}</span>`;
        dom.eventFilters.appendChild(wrap);
        wrap.querySelector('input').addEventListener('change', onFilterChange);
    }
}

function onFilterChange(e) {
    const type = e.target.dataset.type;
    if (e.target.checked) {
        state.hidden.delete(type);
        document.body.classList.remove('hide-' + type);
    } else {
        state.hidden.add(type);
        document.body.classList.add('hide-' + type);
    }
}

export function installFiltersToggle() {
    const section = dom.filtersSection;
    const toggle = dom.filtersToggle;
    if (!section || !toggle) return;

    toggle.addEventListener('click', () => {
        const collapsed = section.dataset.collapsed === 'true';
        section.dataset.collapsed = collapsed ? 'false' : 'true';
        toggle.setAttribute('aria-expanded', collapsed ? 'true' : 'false');
    });
}
