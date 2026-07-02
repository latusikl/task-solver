package pl.latusikl.tasksolver.tools.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ToolResponseDto(String name, String description)
{
}
