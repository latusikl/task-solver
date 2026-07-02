package pl.latusikl.tasksolver.sse.model;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.sse.exception.SseEmitterException;

@Slf4j
public record SseEmitterContext(UUID sessionId, AtomicInteger eventCounter, SseEmitter emitter) implements EmitterCtx
{
	public SseEmitterContext
	{
		Objects.requireNonNull(sessionId, "sessionId must not be null");
		Objects.requireNonNull(eventCounter, "eventCounter must not be null");
		Objects.requireNonNull(emitter, "emitter must not be null");
	}

	@Override
	public void send(final EventType type, final Object data)
	{
		send(type, null, data, true);
	}

	@Override
	public void sendNoThrow(final EventType type, final Object data)
	{
		send(type, null, data, false);
	}

	@Override
	public void send(final EventType type, final UUID agentInstanceId, final Object data)
	{
		send(type, agentInstanceId, data, true);
	}

	@Override
	public void sendNoThrow(final EventType type, final UUID agentInstanceId, final Object data)
	{
		send(type, agentInstanceId, data, false);
	}

	private void send(final EventType type, final UUID agentInstanceId, final Object data, final boolean throwOnError)
	{
		if (data == null)
		{
			log.info("Skipping SSE event {} for session {} — data is null", type, sessionId);
			return;
		}
		final Set<ResponseBodyEmitter.DataWithMediaType> sseEvent = SseEmitter.event()
		                                                                      .comment(buildComment(sessionId, agentInstanceId))
		                                                                      .id(String.valueOf(eventCounter
				                                                                      .incrementAndGet()))
		                                                                      .name(type.name())
		                                                                      .data(data)
		                                                                      .build();

		try
		{
			emitter.send(sseEvent);
		}
		catch (final Exception e)
		{
			if (throwOnError)
			{
				throw new SseEmitterException("Failed to publish the event!", e);
			}
			else
			{
				log.warn("Failed to publish the event for session: {}. Error: {}", sessionId, e.getMessage());
			}
		}
	}

	private static String buildComment(final UUID sessionId, final UUID agentInstanceId)
	{
		if (agentInstanceId == null)
		{
			return String.format("{\"sessionId\":\"%s\"}", sessionId);
		}
		return String.format("{\"sessionId\":\"%s\",\"agentInstanceId\":\"%s\"}", sessionId, agentInstanceId);
	}
}
