package pl.latusikl.tasksolver.sse.model;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface EmitterCtx
{
	UUID sessionId();

	AtomicInteger eventCounter();

	SseEmitter emitter();

	void send(EventType type, Object data);

	void sendNoThrow(EventType type, Object data);

	void send(EventType type, UUID agentInstanceId, Object data);

	void sendNoThrow(EventType type, UUID agentInstanceId, Object data);

}
