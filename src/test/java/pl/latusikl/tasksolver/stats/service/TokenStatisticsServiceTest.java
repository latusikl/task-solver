package pl.latusikl.tasksolver.stats.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.convert.ConversionService;

import pl.latusikl.tasksolver.sse.model.EmitterCtx;
import pl.latusikl.tasksolver.sse.model.EventType;
import pl.latusikl.tasksolver.stats.dto.EventEmitterSessionStatsDto;
import pl.latusikl.tasksolver.stats.entity.SessionTokenStatisticsEntity;
import pl.latusikl.tasksolver.stats.repository.SessionTokenStatisticsRepository;

@ExtendWith(MockitoExtension.class)
class TokenStatisticsServiceTest
{
	@Mock
	private SessionTokenStatisticsRepository repository;

	@Mock
	private ConversionService conversionService;

	@Mock
	private EmitterCtx emitterContext;

	@InjectMocks
	private SessionStatsService tokenStatisticsService;

	@Test
	void shouldSendTokenStatisticsEventWhenStatsExist()
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final SessionTokenStatisticsEntity entity = new SessionTokenStatisticsEntity(sessionId);
		entity.setTotalInputTokens(10);
		entity.setTotalOutputTokens(20);
		entity.setTotalTokens(30);
		entity.setApiCallCount(1);

		final EventEmitterSessionStatsDto dto = new EventEmitterSessionStatsDto(10, 20, 30, 1);

		when(emitterContext.sessionId()).thenReturn(sessionId);
		when(repository.findById(sessionId)).thenReturn(Optional.of(entity));
		when(conversionService.convert(entity, EventEmitterSessionStatsDto.class)).thenReturn(dto);

		// when
		tokenStatisticsService.emitTokenStats(emitterContext);

		// then
		verify(emitterContext).send(EventType.TOKEN_STATISTICS, dto);
	}

	@Test
	void shouldNotSendEventWhenStatsNotFound()
	{
		// given
		final UUID sessionId = UUID.randomUUID();

		when(emitterContext.sessionId()).thenReturn(sessionId);
		when(repository.findById(sessionId)).thenReturn(Optional.empty());

		// when
		tokenStatisticsService.emitTokenStats(emitterContext);

		// then
		verify(emitterContext, never()).send(any(EventType.class), any());
	}
}
