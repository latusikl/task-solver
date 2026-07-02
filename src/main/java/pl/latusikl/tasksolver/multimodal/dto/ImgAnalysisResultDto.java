package pl.latusikl.tasksolver.multimodal.dto;

import org.hibernate.validator.constraints.Length;

import jakarta.validation.constraints.NotBlank;

public record ImgAnalysisResultDto(@NotBlank @Length(min = 5, max = 100) String summary,@Length(min = 5, max = 500) String description)
{ }
