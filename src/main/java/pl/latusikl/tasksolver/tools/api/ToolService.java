package pl.latusikl.tasksolver.tools.api;


import java.util.ArrayList;
import java.util.List;

import org.springframework.data.util.Pair;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.logging.AuditLogger;
import pl.latusikl.tasksolver.tools.api.definition.FunctionToolDefinition;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;
import pl.latusikl.tasksolver.workflow.msg.MsgToolCall;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class ToolService
{
	private final JsonMapper jsonMapper;
	private final ToolRegistry toolRegistry;
	private final AuditLogger auditLogger;

	public ToolCallResponse callTool(final MsgToolCall toolCall, final ToolCallContext toolCtx)
	{
		return callTools(List.of(toolCall), toolCtx).getFirst();
	}

	public List<ToolCallResponse> callTools(final List<Pair<MsgToolCall, ToolCallContext>> toolWithCtxPairs)
	{
		final List<ToolCallResponse> responses = new ArrayList<>();

		for (final Pair<MsgToolCall, ToolCallContext> callContextPair : toolWithCtxPairs)
		{
			if (isFunctionTool(callContextPair.getFirst()))
			{
				responses.add(runFunctionTool(callContextPair.getFirst(), callContextPair.getSecond()));
			}
			else
			{
				responses.add(notSupportedTool(callContextPair.getFirst()));
			}
		}
		return responses;
	}


	public List<ToolCallResponse> callTools(final List<MsgToolCall> toolCalls, final ToolCallContext toolCtx)
	{
		final List<ToolCallResponse> responses = new ArrayList<>();

		for (final MsgToolCall toolCall : toolCalls)
		{
			if (isFunctionTool(toolCall))
			{
				responses.add(runFunctionTool(toolCall, toolCtx));
			}
			else
			{
				responses.add(notSupportedTool(toolCall));
			}
		}
		return responses;
	}

	private ToolCallResponse runFunctionTool(final MsgToolCall tc, final ToolCallContext toolsCallContext)
	{
		try
		{
			final String toolName = tc.function().name();
			final String arguments = tc.function().arguments();

			auditLogger.printToolCall(toolName, tc.id(), arguments, toolsCallContext);

			if (!toolRegistry.hasToolByName(toolName))
			{
				log.warn("No tool with name {} found! Tool call id: {}", tc.function().name(), tc.id());
				final var toolResp = ToolResponse.err("No tool with name %s found. Check the available tools and try again.".formatted(tc.function().name()));
				return new ToolCallResponse(toolResp, tc.id(), AgentLoopState.TOOL_CONTINUE);
			}

			final FunctionToolDefinition<?> tool = toolRegistry.getFunctionTool(toolName);
			final Object params = extractArgs(arguments, tool.paramsClass());
			final ToolCallResponse toolCallResponse = callTool(tool, params, toolsCallContext);

			auditLogger.printToolResponse(toolsCallContext, toolCallResponse);
			return toolCallResponse;
		}
		catch (final JacksonException | ClassCastException e)
		{
			log.warn("Failed to parse tool call arguments! Tool id: {}", tc.id(), e);
			return new ToolCallResponse(
					ToolResponse.err("Failed to parse tool call arguments! Check the format and try again."),
					tc.id(), AgentLoopState.TOOL_CONTINUE);

		}
	}

	private Object extractArgs(final String arguments, final Class<?> paramsClass)
	{
		if (paramsClass == Void.class)
		{
			return null;
		}
		else
		{
			return jsonMapper.readValue(arguments, paramsClass);
		}
	}

	private static ToolCallResponse notSupportedTool(final MsgToolCall toolCall)
	{
		log.warn("Unsupported tool type: {}", toolCall.type());
		return new ToolCallResponse(ToolResponse.err("Unsupported tool type: " + toolCall.type()), toolCall.id(), AgentLoopState.TOOL_CONTINUE);
	}

	private <T> ToolCallResponse callTool(final FunctionToolDefinition<T> tool, final Object params, final ToolCallContext toolCtx)
	{
		return tool.run(tool.paramsClass().cast(params), toolCtx);
	}

	private static boolean isFunctionTool(final MsgToolCall toolCall)
	{
		return toolCall.type().equals("function");
	}

}
