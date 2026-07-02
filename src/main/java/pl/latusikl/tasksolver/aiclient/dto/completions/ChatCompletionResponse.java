package pl.latusikl.tasksolver.aiclient.dto.completions;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatCompletionResponse(
		String id,
		String object,
		Long created,
		String model,
		List<Choice> choices,
		CompletionsUsage usage)
{
}
