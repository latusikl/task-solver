package pl.latusikl.tasksolver.workflow.dto;

import java.util.UUID;

import lombok.Builder;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.workflow.entity.SessionEntity;

@Builder
public record OrchestratedSession(
		SessionEntity session,
		AgentInstanceEntity orchestrator
)
{
	public UUID sessionId()
	{
		return session.getId();
	}

	public UUID orchestratorId()
	{
		return orchestrator.getId();
	}
}
