package pl.latusikl.tasksolver.tools.api.definition;

import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionDefinition;
import pl.latusikl.tasksolver.tools.api.exception.InvalidToolDefinitionException;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;

public interface FunctionToolDefinition<T>
{
	String TOOL_RUN_METHOD = "run";
	String TOOL_NAME_METHOD = "toolName";
	String TOOL_DEF_METHOD = "definition";
	String TOOL_PARAM_SUMMARY_METHOD = "summary";

	ToolCallResponse run(T params, ToolCallContext ctx);

	default Class<T> paramsClass()
	{
		throw new InvalidToolDefinitionException(
				"Tool must provide the params class");
	}

	default String toolName()
	{
		throw new InvalidToolDefinitionException(
				"Tool must provide the tool name");
	}

	default String summary()
	{
		throw new InvalidToolDefinitionException(
				"Tool must provide the tool summary");
	}

	default FunctionDefinition definition()
	{
		throw new InvalidToolDefinitionException(
				"Tool must provide the function definition");
	}
}
