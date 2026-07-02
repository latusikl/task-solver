package pl.latusikl.tasksolver.aiclient.dto.completions;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FunctionDefinition(String name, String description, FunctionParams parameters)
{
}
