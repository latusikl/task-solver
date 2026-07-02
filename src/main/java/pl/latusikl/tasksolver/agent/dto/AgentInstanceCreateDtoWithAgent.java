package pl.latusikl.tasksolver.agent.dto;

import pl.latusikl.tasksolver.agent.entity.AgentEntity;

public record AgentInstanceCreateDtoWithAgent(AgentInstanceCreationDto userInput, AgentEntity agent)
{
}
