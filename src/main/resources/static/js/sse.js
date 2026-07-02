// SSE wire-format parser. Yields parsed event objects from a Response body stream.

export async function* parseSseStream(body) {
    const reader = body.getReader();
    const decoder = new TextDecoder();
    let buf = '';
    while (true) {
        const {value, done} = await reader.read();
        if (done) {
            if (buf.length > 0) {
                const tail = parseBlock(buf);
                if (tail.type) yield tail;
            }
            break;
        }
        buf += decoder.decode(value, {stream: true});
        buf = buf.replace(/\r\n/g, '\n');
        let idx;
        while ((idx = buf.indexOf('\n\n')) !== -1) {
            const block = buf.slice(0, idx);
            buf = buf.slice(idx + 2);
            const parsed = parseBlock(block);
            if (parsed.type) yield parsed;
        }
    }
}

function parseBlock(block) {
    const out = {
        type: null,
        id: null,
        sessionId: null,
        agentInstanceId: null,
        data: '',
        payload: null
    };
    const dataLines = [];
    for (const raw of block.split('\n')) {
        if (!raw) continue;
        if (raw.startsWith(':')) {
            const meta = raw.slice(1).trim();
            if (!meta) continue;
            try {
                const obj = JSON.parse(meta);
                if (obj && typeof obj === 'object') Object.assign(out, obj);
            } catch (_) { /* keepalive comment, ignore */
            }
        } else if (raw.startsWith('event:')) {
            out.type = raw.slice(6).trim();
        } else if (raw.startsWith('id:')) {
            out.id = raw.slice(3).trim();
        } else if (raw.startsWith('data:')) {
            dataLines.push(raw.slice(5).replace(/^ /, ''));
        }
    }
    const joined = dataLines.join('\n');
    out.data = joined;
    try {
        out.payload = JSON.parse(joined);
    } catch (_) {
        out.payload = joined;
    }
    return out;
}
