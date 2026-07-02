package pl.latusikl.tasksolver.stats.service;

import java.util.UUID;

import org.springframework.core.convert.ConversionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.aiclient.dto.completions.CompletionsUsage;
import pl.latusikl.tasksolver.aiclient.dto.stt.TranscriptionUsage;
import pl.latusikl.tasksolver.sse.model.EmitterCtx;
import pl.latusikl.tasksolver.sse.model.EventType;
import pl.latusikl.tasksolver.stats.dto.EventEmitterSessionStatsDto;
import pl.latusikl.tasksolver.stats.entity.SessionTokenStatisticsEntity;
import pl.latusikl.tasksolver.stats.exception.TokenStatisticsNotFoundException;
import pl.latusikl.tasksolver.stats.repository.SessionTokenStatisticsRepository;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionStatsService
{
	private final SessionTokenStatisticsRepository repository;
	private final ConversionService conversionService;

	@Transactional
	public void recordApiUsage(final UUID sessionId, final CompletionsUsage usage)
	{
		if (usage == null || sessionId == null)
		{
			log.warn("Skipping token statistics recording not all data provided for completions usage. SessionID: {} | Usage: {}", sessionId, usage);
			return;
		}

		final SessionTokenStatisticsEntity stats = repository.findById(sessionId)
		                                                     .orElse(new SessionTokenStatisticsEntity(sessionId));

		stats.setTotalInputTokens(stats.getTotalInputTokens() + valueWithFallback(usage.promptTokens()));
		stats.setTotalOutputTokens(stats.getTotalOutputTokens() + valueWithFallback(usage.completionTokens()));
		stats.setTotalTokens(stats.getTotalTokens() + valueWithFallback(usage.totalTokens()));
		stats.setApiCallCount(stats.getApiCallCount() + 1);

		repository.save(stats);
	}

	@Transactional
	public void recordApiUsage(final UUID sessionId, final TranscriptionUsage usage)
	{
		if (usage == null || sessionId == null)
		{
			log.warn("Skipping token statistics recording not all data provided for transcription usage. SessionID: {} | Usage: {}", sessionId, usage);
			return;
		}

		final SessionTokenStatisticsEntity stats = repository.findById(sessionId)
		                                                     .orElse(new SessionTokenStatisticsEntity(sessionId));

		stats.setTotalInputTokens(stats.getTotalInputTokens() + valueWithFallback(usage.inputTokens()));
		stats.setTotalOutputTokens(stats.getTotalOutputTokens() + valueWithFallback(usage.outputTokens()));
		stats.setTotalTokens(stats.getTotalTokens() + valueWithFallback(usage.totalTokens()));
		stats.setApiCallCount(stats.getApiCallCount() + 1);

		repository.save(stats);
	}

	@Transactional
	public void recordApiCall(final UUID sessionId)
	{
		if (sessionId == null)
		{
			log.warn("Skipping token statistics recording not all data provided for transcription usage. SessionID: {}", sessionId);
			return;
		}

		final SessionTokenStatisticsEntity stats = repository.findById(sessionId)
		                                                     .orElse(new SessionTokenStatisticsEntity(sessionId));

		stats.setApiCallCount(stats.getApiCallCount() + 1);
		repository.save(stats);
	}


	private Integer valueWithFallback(final Integer integer)
	{
		return integer != null ? integer : 0;
	}

	public SessionTokenStatisticsEntity getSessionStatistics(final UUID sessionId)
	{
		return repository.findById(sessionId).orElseThrow(() -> new TokenStatisticsNotFoundException("Statistics not found for session: " + sessionId));
	}

	public void emitTokenStats(final EmitterCtx emitterContext)
	{
		final UUID sessionId = emitterContext.sessionId();

		try
		{
			final SessionTokenStatisticsEntity statsEntity = getSessionStatistics(sessionId);
			emitStats(emitterContext, statsEntity);
		}
		catch (final TokenStatisticsNotFoundException e)
		{
			log.warn("No token statistics found for session: {}. Statistics will not be emitted.", sessionId);
		}
	}

	private void emitStats(final EmitterCtx emitterContext, final SessionTokenStatisticsEntity stats)
	{
		final var dto = conversionService.convert(stats, EventEmitterSessionStatsDto.class);
		if (dto != null)
		{
			emitterContext.send(EventType.TOKEN_STATISTICS, dto);
		}
		else
		{
			log.warn("Failed to convert SessionTokenStatisticsEntity to EventEmitterSessionStatsDto for sessionId: {}",
					emitterContext.sessionId());
		}
	}


}
