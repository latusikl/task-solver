package pl.latusikl.tasksolver.tools.api.model;

import pl.latusikl.tasksolver.agent.model.AgentLoopState;

public record ToolCallResponse(ToolResponse response, String callId, AgentLoopState requestedAgentLoopState)
{
	public static ToolCallResponse proceed(final ToolResponse dto, final ToolCallContext toolCtx)
	{
		return new ToolCallResponse(dto, toolCtx.toolCallId(), AgentLoopState.TOOL_CONTINUE);
	}

	public static ToolCallResponse stop(final ToolResponse dto, final ToolCallContext toolCtx)
	{
		return new ToolCallResponse(dto, toolCtx.toolCallId(), AgentLoopState.TOOL_STOP);
	}

	public boolean isToolStop()
	{
		return requestedAgentLoopState == AgentLoopState.TOOL_STOP;
	}
}
