package pl.latusikl.tasksolver.plan.exception;

import java.util.UUID;

public class PlanNotFoundException extends RuntimeException
{
	public PlanNotFoundException(final UUID agentInstanceId)
	{
		super("Plan not found for agent instance: " + agentInstanceId);
	}
}
