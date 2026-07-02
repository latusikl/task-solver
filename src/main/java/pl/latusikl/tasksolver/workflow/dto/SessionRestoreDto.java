package pl.latusikl.tasksolver.workflow.dto;


import org.hibernate.validator.constraints.Length;

import jakarta.validation.constraints.NotBlank;

public record SessionRestoreDto(@NotBlank @Length(min = 2, max = 5000) String userInput)
{
}
