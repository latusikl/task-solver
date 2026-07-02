// Entry point: bootstraps the UI, wires event listeners, exposes debug hook.

import {state} from './state.js';
import {dom} from './dom.js';
import {setStatus} from './status.js';
import {renderTokens} from './tokens.js';
import {buildFilterCheckboxes, installFiltersToggle} from './filters.js';
import {installTransportDrawerToggle} from './transport.js';
import {installCharCounter, installComposerAutogrow, wireForm} from './composer.js';
import {installCtrlC, installCtrlEnter} from './keyboard.js';
import {toggleMute} from './audio.js';
import {loadAgents} from './agents.js';

function init() {
    renderTokens();
    buildFilterCheckboxes();
    wireForm();
    installCtrlC();
    installCtrlEnter();
    installComposerAutogrow();
    installCharCounter();
    installTransportDrawerToggle();
    installFiltersToggle();
    if (dom.muteBtn) dom.muteBtn.addEventListener('click', toggleMute);
    loadAgents();
    setStatus('idle', 'IDLE');
}

init();

window.cmdCenter = {state, loadAgents};
