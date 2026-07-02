package pl.latusikl.tasksolver.sse;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.sse.exception.EmitterAlreadyExistsException;
import pl.latusikl.tasksolver.sse.exception.EmitterNotFoundException;
import pl.latusikl.tasksolver.sse.model.EmitterCtx;
import pl.latusikl.tasksolver.sse.model.EventType;
import pl.latusikl.tasksolver.sse.model.SseEmitterContext;

@Slf4j
@Service
public class SseEventService
{
	private final Map<UUID, EmitterCtx> emitters = new ConcurrentHashMap<>();
	private final long emitterTimeoutMs;

	public SseEventService(@Value("${ai.sse.timeout-ms:900000}") final long emitterTimeoutMs)
	{
		this.emitterTimeoutMs = emitterTimeoutMs;
	}

	public EmitterCtx createEmitterContext(final UUID sessionId)
	{
		if (hasEmitter(sessionId))
		{
			throw new EmitterAlreadyExistsException("Emitter already exists for session: " + sessionId);
		}

		final SseEmitter emitter = newEmitter();

		addOnCompletionCallback(sessionId, emitter);
		addOnTimeoutCallback(sessionId, emitter);
		addOnErrorCallback(sessionId, emitter);

		final var emitterContext = new SseEmitterContext(sessionId, new AtomicInteger(0), emitter);
		emitters.put(sessionId, emitterContext);

		return emitterContext;
	}

	protected SseEmitter newEmitter()
	{
		return new SseEmitter(emitterTimeoutMs);
	}

	private void addOnTimeoutCallback(final UUID sessionId, final SseEmitter emitter)
	{
		emitter.onTimeout(() -> {
			log.error("SSE connection timed out after {} for session {}", emitterTimeoutMs, sessionId);
			cleanupEmitter(sessionId);
		});
	}

	private void addOnCompletionCallback(final UUID sessionId, final SseEmitter emitter)
	{
		emitter.onCompletion(() -> {
			log.info("SSE connection completed for session: {}", sessionId);
			emitters.remove(sessionId);
		});
	}

	private void addOnErrorCallback(final UUID sessionId, final SseEmitter emitter)
	{
		emitter.onError(e -> {
			log.warn("SSE connection error for session: {}", sessionId);
			cleanupEmitter(sessionId);
		});
	}

	private void cleanupEmitter(final UUID sessionId)
	{
		emitters.remove(sessionId);
		log.info("Emitter removed and session stopped for session: {}", sessionId);
	}

	public boolean hasEmitter(final UUID sessionId)
	{
		return emitters.containsKey(sessionId);
	}

	public void sendEvent(final UUID sessionId, final EventType eventType, final Object data)
	{
		final EmitterCtx emitterContext = requireEmitter(sessionId);
		emitterContext.send(eventType, data);
	}

	public void complete(final UUID sessionId)
	{
		requireEmitter(sessionId).emitter().complete();
	}

	public void completeWithError(final UUID sessionId, final Throwable error)
	{
		requireEmitter(sessionId).emitter().completeWithError(error);
	}

	private EmitterCtx requireEmitter(final UUID sessionId)
	{
		final EmitterCtx emitterContext = emitters.get(sessionId);
		if (emitterContext == null)
		{
			throw new EmitterNotFoundException("No emitter found for session: " + sessionId);
		}
		return emitterContext;
	}
}
