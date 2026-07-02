package pl.latusikl.tasksolver.sse;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import pl.latusikl.tasksolver.sse.exception.SseEmitterException;
import pl.latusikl.tasksolver.sse.model.EmitterCtx;
import pl.latusikl.tasksolver.sse.model.EventType;
import pl.latusikl.tasksolver.sse.model.SseEmitterContext;

@ExtendWith(MockitoExtension.class)
class SseEmitterContextTest
{
	@Mock
	private SseEmitter emitter;

	private UUID sessionId;
	private AtomicInteger counter;
	private EmitterCtx context;

	private static String eventField(final Set<ResponseBodyEmitter.DataWithMediaType> dataParts)
	{
		final StringBuilder sb = new StringBuilder();
		for (final ResponseBodyEmitter.DataWithMediaType part : dataParts)
		{
			sb.append(part.getData());
		}
		return sb.toString();
	}

	@BeforeEach
	void setUp()
	{
		sessionId = UUID.randomUUID();
		counter = new AtomicInteger(0);
		context = new SseEmitterContext(sessionId, counter, emitter);
	}

	@Test
	void send_incrementsCounterAndDelegatesToEmitter() throws IOException
	{
		doNothing().when(emitter).send(any(Set.class));

		context.send(EventType.INFO, "payload");

		assertEquals(1, counter.get());

		final ArgumentCaptor<Set<ResponseBodyEmitter.DataWithMediaType>> captor = ArgumentCaptor.forClass(Set.class);
		verify(emitter).send(captor.capture());

		final var dataParts = captor.getValue();
		assertTrue(eventField(dataParts).contains(EventType.INFO.name()),
				"event name should be INFO, got: " + eventField(dataParts));
		assertTrue(eventField(dataParts).contains("payload"),
				"event payload should be present, got: " + eventField(dataParts));
		assertTrue(eventField(dataParts).contains(sessionId.toString()),
				"comment should embed session id, got: " + eventField(dataParts));
		assertTrue(eventField(dataParts).contains("id:1"),
				"event id should match counter value, got: " + eventField(dataParts));
	}

	@Test
	void send_throwsSseEmitterException_whenEmitterThrowsIOException() throws IOException
	{
		doThrow(new IOException("client gone")).when(emitter).send(any(Set.class));

		final SseEmitterException ex = assertThrows(SseEmitterException.class,
				() -> context.send(EventType.ERROR, "boom"));
		assertSame(IOException.class, ex.getCause().getClass());
	}

	@Test
	void sendNoThrow_swallowsIOException() throws IOException
	{
		doThrow(new IOException("client gone")).when(emitter).send(any(Set.class));

		assertDoesNotThrow(() -> context.sendNoThrow(EventType.ERROR, "boom"));
		verify(emitter).send(any(Set.class));
	}

	@Test
	void send_buildsEventWithSessionIdComment() throws IOException
	{
		doNothing().when(emitter).send(any(Set.class));

		context.send(EventType.RESULT, "result-payload");

		final ArgumentCaptor<Set<ResponseBodyEmitter.DataWithMediaType>> captor = ArgumentCaptor.forClass(Set.class);
		verify(emitter).send(captor.capture());

		final String rendered = eventField(captor.getValue());
		final String expectedComment = "{\"sessionId\":\"" + sessionId + "\"}";
		assertTrue(rendered.contains(expectedComment),
				"comment should be JSON with sessionId only, got: " + rendered);
	}

	@Test
	void send_3arg_includesAgentInstanceIdInJsonComment() throws IOException
	{
		doNothing().when(emitter).send(any(Set.class));
		final UUID agentInstanceId = UUID.randomUUID();

		context.send(EventType.AGENT_MSG, agentInstanceId, "agent-payload");

		final ArgumentCaptor<Set<ResponseBodyEmitter.DataWithMediaType>> captor = ArgumentCaptor.forClass(Set.class);
		verify(emitter).send(captor.capture());

		final String rendered = eventField(captor.getValue());
		final String expectedComment = "{\"sessionId\":\"" + sessionId + "\",\"agentInstanceId\":\"" + agentInstanceId + "\"}";
		assertTrue(rendered.contains(expectedComment),
				"comment should embed both ids as JSON, got: " + rendered);
	}

	@Test
	void send_3arg_withNullInstanceId_fallsBackToSessionOnlyComment() throws IOException
	{
		doNothing().when(emitter).send(any(Set.class));

		context.send(EventType.INFO, null, "payload");

		final ArgumentCaptor<Set<ResponseBodyEmitter.DataWithMediaType>> captor = ArgumentCaptor.forClass(Set.class);
		verify(emitter).send(captor.capture());

		final String rendered = eventField(captor.getValue());
		final String expectedComment = "{\"sessionId\":\"" + sessionId + "\"}";
		assertTrue(rendered.contains(expectedComment),
				"null instanceId should produce session-only JSON comment, got: " + rendered);
	}

	@Test
	void sendNoThrow_3arg_includesAgentInstanceIdInJsonComment() throws IOException
	{
		doNothing().when(emitter).send(any(Set.class));
		final UUID agentInstanceId = UUID.randomUUID();

		context.sendNoThrow(EventType.TOOL_MSG, agentInstanceId, "tool-payload");

		final ArgumentCaptor<Set<ResponseBodyEmitter.DataWithMediaType>> captor = ArgumentCaptor.forClass(Set.class);
		verify(emitter).send(captor.capture());

		final String rendered = eventField(captor.getValue());
		final String expectedComment = "{\"sessionId\":\"" + sessionId + "\",\"agentInstanceId\":\"" + agentInstanceId + "\"}";
		assertTrue(rendered.contains(expectedComment),
				"comment should embed both ids as JSON, got: " + rendered);
	}

	@Test
	void send_3arg_throwsSseEmitterException_whenEmitterThrowsIOException() throws IOException
	{
		doThrow(new IOException("client gone")).when(emitter).send(any(Set.class));
		final UUID agentInstanceId = UUID.randomUUID();

		final SseEmitterException ex = assertThrows(SseEmitterException.class,
				() -> context.send(EventType.ERROR, agentInstanceId, "boom"));
		assertSame(IOException.class, ex.getCause().getClass());
	}

	@Test
	void sendNoThrow_3arg_swallowsIOException() throws IOException
	{
		doThrow(new IOException("client gone")).when(emitter).send(any(Set.class));
		final UUID agentInstanceId = UUID.randomUUID();

		assertDoesNotThrow(() -> context.sendNoThrow(EventType.ERROR, agentInstanceId, "boom"));
		verify(emitter).send(any(Set.class));
	}

	@Test
	void send_eachInvocationIncrementsCounterMonotonically() throws IOException
	{
		doNothing().when(emitter).send(any(Set.class));

		context.send(EventType.INFO, "a");
		context.send(EventType.INFO, "b");
		context.send(EventType.INFO, "c");

		assertEquals(3, counter.get());
	}
}
