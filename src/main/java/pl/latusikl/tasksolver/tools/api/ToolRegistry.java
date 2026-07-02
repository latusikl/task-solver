package pl.latusikl.tasksolver.tools.api;

import static org.springframework.beans.factory.config.BeanDefinition.ROLE_INFRASTRUCTURE;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.context.annotation.Role;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionDefinition;
import pl.latusikl.tasksolver.tools.api.definition.FunctionToolDefinition;

@Slf4j
@Component
@Role(ROLE_INFRASTRUCTURE)
public class ToolRegistry
{
	private final Map<String, FunctionToolDefinition<?>> functionToolMap = new HashMap<>();

	public void register(final FunctionToolDefinition<?> tool)
	{
		final String name = tool.toolName();
		if (functionToolMap.containsKey(name))
		{
			final var firstToolClass = functionToolMap.get(name).getClass().getSimpleName();
			final var secondToolClass = tool.getClass().getSimpleName();
			throw new IllegalStateException("Duplicate tool name '%s' for tools '%s' and '%s'".formatted(name, firstToolClass, secondToolClass));
		}
		functionToolMap.put(name, tool);
	}

	public FunctionToolDefinition<?> getFunctionTool(final String toolName)
	{
		return functionToolMap.get(toolName);
	}

	public FunctionDefinition getDefinition(final String toolName)
	{
		return functionToolMap.get(toolName).definition();
	}

	public List<FunctionDefinition> getDefinitions(final List<String> toolNames)
	{
		return toolNames.stream()
		                .map(functionToolMap::get)
		                .filter(Objects::nonNull)
		                .map(FunctionToolDefinition::definition)
		                .toList();
	}

	public boolean hasToolByName(final String toolName)
	{
		return functionToolMap.containsKey(toolName);
	}

	public Set<String> getRegisteredToolNames()
	{
		return Collections.unmodifiableSet(functionToolMap.keySet());
	}
}
