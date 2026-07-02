package pl.latusikl.tasksolver.tools.api.dto;

import tools.jackson.databind.JsonNode;

public record VerifyResponseDto(String id, JsonNode response)
{
}
