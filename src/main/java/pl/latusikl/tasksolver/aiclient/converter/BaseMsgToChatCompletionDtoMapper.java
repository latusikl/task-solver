package pl.latusikl.tasksolver.aiclient.converter;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import pl.latusikl.tasksolver.aiclient.dto.completions.ChatCompletionRequest;
import pl.latusikl.tasksolver.aiclient.dto.completions.ToolDefinition;
import pl.latusikl.tasksolver.tools.api.ToolRegistry;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;

@Component
public class BaseMsgToChatCompletionDtoMapper
{
	private static final String FUNCTION_TOOL_TYPE = "function";
	private final String defaultModel;
	private final ToolRegistry toolRegistry;

	public BaseMsgToChatCompletionDtoMapper(@Value("${ai.agent.default.model}") final String aiModel, final ToolRegistry toolRegistry)
	{
		this.defaultModel = aiModel;
		this.toolRegistry = toolRegistry;
	}

	public ChatCompletionRequest map(final List<BaseMsg> messages, final List<String> toolNames, final String model, final UUID sessionId)
	{
		return ChatCompletionRequest.builder()
		                            .sessionId(sessionId)
		                            .model(model)
		                            .messages(messages)
		                            .tools(getToolDefinitions(toolNames))
		                            .build();
	}


	public ChatCompletionRequest map(final List<BaseMsg> messages, final List<String> toolNames, final UUID sessionId)
	{
		return map(messages, toolNames, defaultModel, sessionId);
	}

	private List<ToolDefinition> getToolDefinitions(final List<String> toolNames)
	{
		return toolRegistry.getDefinitions(toolNames)
		                   .stream()
		                   .map(functionDefinition -> ToolDefinition.builder()
		                                                            .type(FUNCTION_TOOL_TYPE)
		                                                            .function(functionDefinition)
		                                                            .build()
		                   )
		                   .toList();
	}
}
