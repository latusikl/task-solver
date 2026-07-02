package pl.latusikl.tasksolver.tools.api.model;

import java.util.UUID;

import pl.latusikl.tasksolver.sse.model.EmitterCtx;

public record ToolCallContext(UUID sessionId, UUID agentInstanceId, UUID agentId, EmitterCtx emitterCtx, String toolCallId)
{
}
