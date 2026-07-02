package pl.latusikl.tasksolver.agent.model;

import java.util.UUID;

import pl.latusikl.tasksolver.sse.model.EmitterCtx;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;

public record InstanceExecutionCtx(UUID sessionId, UUID instanceId, UUID agentId, BaseMsg usrInputMsg, EmitterCtx emitterCtx)
{
}
