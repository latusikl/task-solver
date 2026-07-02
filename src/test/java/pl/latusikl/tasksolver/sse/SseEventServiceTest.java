package pl.latusikl.tasksolver.sse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import java.util.UUID;
import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import pl.latusikl.tasksolver.sse.exception.EmitterAlreadyExistsException;
import pl.latusikl.tasksolver.sse.exception.EmitterNotFoundException;
import pl.latusikl.tasksolver.sse.exception.SseEmitterException;
import pl.latusikl.tasksolver.sse.model.EmitterCtx;
import pl.latusikl.tasksolver.sse.model.EventType;

@ExtendWith(MockitoExtension.class)
class SseEventServiceTest
{
	@Mock
	private SseEmitter mockEmitter;

	private SseEventService service;

	@BeforeEach
	void setUp()
	{
		service = new SseEventService(1000L)
		{
			@Override
			protected SseEmitter newEmitter()
			{
				return mockEmitter;
			}
		};
	}

	@Test
	void createEmitterContext_returnsContextAndRegistersEmitter()
	{
		final UUID sessionId = UUID.randomUUID();

		final EmitterCtx context = service.createEmitterContext(sessionId);

		assertNotNull(context);
		assertEquals(sessionId, context.sessionId());
		assertEquals(0, context.eventCounter().get());
		assertSame(mockEmitter, context.emitter());
		assertTrue(service.hasEmitter(sessionId));
	}

	@Test
	void createEmitterContext_duplicateSession_throws()
	{
		final UUID sessionId = UUID.randomUUID();
		service.createEmitterContext(sessionId);

		assertThrows(EmitterAlreadyExistsException.class, () -> service.createEmitterContext(sessionId));
	}

	@Test
	void hasEmitter_returnsFalseForUnknownSession()
	{
		assertFalse(service.hasEmitter(UUID.randomUUID()));
	}

	@Test
	void sendEvent_unknownSession_throws()
	{
		assertThrows(EmitterNotFoundException.class,
				() -> service.sendEvent(UUID.randomUUID(), EventType.INFO, "data"));
	}

	@Test
	void sendEvent_incrementsEventCounter() throws IOException
	{
		final UUID sessionId = UUID.randomUUID();
		final EmitterCtx context = service.createEmitterContext(sessionId);

		service.sendEvent(sessionId, EventType.INFO, "first");
		service.sendEvent(sessionId, EventType.INFO, "second");

		assertEquals(2, context.eventCounter().get());
		verify(mockEmitter, times(2)).send(any(java.util.Set.class));
	}

	@Test
	void sendEvent_propagatesIoExceptionAsSseEmitterException() throws IOException
	{
		final UUID sessionId = UUID.randomUUID();
		service.createEmitterContext(sessionId);

		doThrow(new IOException("boom")).when(mockEmitter).send(any(java.util.Set.class));

		final SseEmitterException ex = assertThrows(SseEmitterException.class,
				() -> service.sendEvent(sessionId, EventType.INFO, "data"));
		assertNotNull(ex.getCause());
		assertEquals("boom", ex.getCause().getMessage());
	}

	@Test
	void onCompletionCallback_removesEmitter()
	{
		final UUID sessionId = UUID.randomUUID();
		final ArgumentCaptor<Runnable> captor = ArgumentCaptor.forClass(Runnable.class);

		service.createEmitterContext(sessionId);
		verify(mockEmitter).onCompletion(captor.capture());

		captor.getValue().run();

		assertFalse(service.hasEmitter(sessionId));
	}

	@Test
	void onTimeoutCallback_removesEmitter()
	{
		final UUID sessionId = UUID.randomUUID();
		final ArgumentCaptor<Runnable> captor = ArgumentCaptor.forClass(Runnable.class);

		service.createEmitterContext(sessionId);
		verify(mockEmitter).onTimeout(captor.capture());

		captor.getValue().run();

		assertFalse(service.hasEmitter(sessionId));
	}

	@Test
	void onErrorCallback_removesEmitter()
	{
		final UUID sessionId = UUID.randomUUID();
		@SuppressWarnings("unchecked") final ArgumentCaptor<Consumer<Throwable>> captor = ArgumentCaptor.forClass(Consumer.class);

		service.createEmitterContext(sessionId);
		verify(mockEmitter).onError(captor.capture());

		captor.getValue().accept(new RuntimeException("err"));

		assertFalse(service.hasEmitter(sessionId));
	}

	@Test
	void complete_unknownSession_throws()
	{
		assertThrows(EmitterNotFoundException.class, () -> service.complete(UUID.randomUUID()));
	}

	@Test
	void complete_invokesEmitterComplete()
	{
		final UUID sessionId = UUID.randomUUID();
		service.createEmitterContext(sessionId);

		service.complete(sessionId);

		verify(mockEmitter).complete();
	}

	@Test
	void completeWithError_invokesEmitterCompleteWithError()
	{
		final UUID sessionId = UUID.randomUUID();
		service.createEmitterContext(sessionId);
		final RuntimeException error = new RuntimeException("fail");

		service.completeWithError(sessionId, error);

		verify(mockEmitter).completeWithError(error);
	}

	@Test
	void completeWithError_unknownSession_throws()
	{
		assertThrows(EmitterNotFoundException.class,
				() -> service.completeWithError(UUID.randomUUID(), new RuntimeException()));
	}

}
