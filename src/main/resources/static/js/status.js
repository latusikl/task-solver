// Header status LED state + label.

import {dom} from './dom.js';

export function setStatus(stateName, label) {
    dom.statusLed.dataset.state = stateName;
    const text = (label || stateName).toUpperCase();
    if (dom.statusLedText) dom.statusLedText.textContent = text;
    else dom.statusLed.textContent = text;
}
