package pl.latusikl.tasksolver.tools.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;

public record VerifyRequestDto(@NotBlank(message = "Id for verify request must be provided") String id, @NotNull JsonNode answerData)
{
}
