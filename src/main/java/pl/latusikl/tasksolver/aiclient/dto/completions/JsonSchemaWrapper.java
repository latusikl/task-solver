package pl.latusikl.tasksolver.aiclient.dto.completions;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Builder;
import tools.jackson.databind.JsonNode;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record JsonSchemaWrapper(
		String name,
		Boolean strict,
		JsonNode schema)
{
}
