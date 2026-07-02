package pl.latusikl.tasksolver.aiclient.dto.completions;

import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FunctionParams(
		String type,
		Map<String, FunctionParamDesc> properties,
		List<String> required)
{
}
