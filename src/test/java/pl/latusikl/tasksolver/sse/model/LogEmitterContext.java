package pl.latusikl.tasksolver.sse.model;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import lombok.extern.slf4j.Slf4j;

/// Test-only EmitterCtx implementation that logs events instead of sending them via SSE.
/// Used in unit tests to satisfy EmitterCtx dependencies without a real SSE connection.
@Slf4j
public class LogEmitterContext implements EmitterCtx
{
	private final UUID sessionId;
	private final AtomicInteger eventCounter = new AtomicInteger(0);

	public LogEmitterContext(final UUID sessionId)
	{
		this.sessionId = sessionId;
	}

	@Override
	public UUID sessionId()
	{
		return sessionId;
	}

	@Override
	public AtomicInteger eventCounter()
	{
		return eventCounter;
	}

	@Override
	public SseEmitter emitter()
	{
		return null;
	}

	@Override
	public void send(final EventType type, final Object data)
	{
		log.debug("[SSE-LOG] session={} type={} data={}", sessionId, type, data);
	}

	@Override
	public void sendNoThrow(final EventType type, final Object data)
	{
		send(type, data);
	}

	@Override
	public void send(final EventType type, final UUID agentInstanceId, final Object data)
	{
		log.debug("[SSE-LOG] session={} instance={} type={} data={}", sessionId, agentInstanceId, type, data);
	}

	@Override
	public void sendNoThrow(final EventType type, final UUID agentInstanceId, final Object data)
	{
		send(type, agentInstanceId, data);
	}
}
