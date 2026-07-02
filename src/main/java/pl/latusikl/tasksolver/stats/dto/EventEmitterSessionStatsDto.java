package pl.latusikl.tasksolver.stats.dto;

public record EventEmitterSessionStatsDto(Integer totalInputTokens,
                                          Integer totalOutputTokens,
                                          Integer totalTokens,
                                          Integer apiCallCount)
{
}
