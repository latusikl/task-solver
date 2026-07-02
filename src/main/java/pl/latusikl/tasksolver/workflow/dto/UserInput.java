package pl.latusikl.tasksolver.workflow.dto;

import jakarta.validation.constraints.NotEmpty;

public record UserInput(@NotEmpty String sessionID, @NotEmpty String msg)
{
}
