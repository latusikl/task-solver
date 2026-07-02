package pl.latusikl.tasksolver.stats.dto;

import java.util.UUID;

import lombok.Builder;

@Builder
public record ApiTokenStatisticsResponse(
		UUID sessionId,
		Integer totalInputTokens,
		Integer totalOutputTokens,
		Integer totalTokens,
		Integer apiCallCount
)
{
}
