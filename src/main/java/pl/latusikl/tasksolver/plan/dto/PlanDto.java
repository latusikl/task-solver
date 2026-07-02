package pl.latusikl.tasksolver.plan.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PlanDto(UUID agentInstanceId,
                      List<PlanStepDto> steps,
                      int currentStep,
                      int stepCount,
                      PlanStatus status,
                      Instant updatedAt)
{
	public String currentStepDesc()
	{
		if (currentStep <= stepCount)
		{
			return steps.get(currentStep - 1).description();
		}
		return "No current plan step available.";

	}
}
