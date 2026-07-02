package pl.latusikl.tasksolver.tools.api.model;

public record ToolCallSseEvent(String callId, String toolName, Object arguments)
{
}
