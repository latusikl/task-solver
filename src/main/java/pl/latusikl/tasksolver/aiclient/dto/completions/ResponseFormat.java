package pl.latusikl.tasksolver.aiclient.dto.completions;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResponseFormat(
		String type,
		@JsonProperty("json_schema") JsonSchemaWrapper jsonSchema)
{
}
