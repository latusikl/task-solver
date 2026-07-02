// Pure helper utilities shared across modules.

export function escapeHtml(s) {
    return String(s == null ? '' : s)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

export function shortId(id) {
    if (!id) return '?';
    return id.split('-')[0];
}

export function stringifyPayload(p) {
    if (p == null) return '';
    if (typeof p === 'string') return p;
    return safePretty(p);
}

export function safePretty(v) {
    try {
        return JSON.stringify(v, null, 2);
    } catch (_) {
        return String(v);
    }
}

export function truncate(s, max) {
    const str = String(s == null ? '' : s);
    if (str.length <= max) return str;
    return str.slice(0, max - 1).trimEnd() + '…';
}

export function formatTimestamp(d) {
    const hh = String(d.getHours()).padStart(2, '0');
    const mm = String(d.getMinutes()).padStart(2, '0');
    const ss = String(d.getSeconds()).padStart(2, '0');
    return hh + ':' + mm + ':' + ss;
}

export function fmtNum(n) {
    return Number(n || 0).toLocaleString('en-US');
}
