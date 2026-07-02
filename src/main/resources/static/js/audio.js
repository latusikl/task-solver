// Audio playback queue for PLAY_SOUND events plus mute toggle.

import {state} from './state.js';
import {dom} from './dom.js';

export function enqueueAudio(base64) {
    if (state.muted || !base64) return;
    state.audioQueue.push(base64);
    if (!state.audioPlaying) drainAudioQueue();
}

function drainAudioQueue() {
    if (state.muted || state.audioQueue.length === 0) {
        state.audioPlaying = false;
        return;
    }
    const base64 = state.audioQueue.shift();
    const audio = new Audio('data:audio/mpeg;base64,' + base64);
    state.audioPlaying = true;
    audio.addEventListener('ended', drainAudioQueue, {once: true});
    audio.addEventListener('error', drainAudioQueue, {once: true});
    audio.play().catch(() => drainAudioQueue());
}

export function toggleMute() {
    state.muted = !state.muted;
    dom.muteBtn.setAttribute('aria-pressed', String(state.muted));
    if (state.muted) {
        state.audioQueue.length = 0;
        state.audioPlaying = false;
    }
}
