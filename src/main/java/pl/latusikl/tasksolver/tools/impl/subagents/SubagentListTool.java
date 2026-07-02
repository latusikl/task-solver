package pl.latusikl.tasksolver.tools.impl.subagents;

import java.util.List;

import lombok.RequiredArgsConstructor;
import pl.latusikl.tasksolver.agent.service.AgentService;
import pl.latusikl.tasksolver.tools.api.ToolRegistry;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;

@FunctionTool(
		name = "subagent-list",
		summary = "List available sub-agents and their capabilities",
		description = """
				Check what subagents are available to delegate to.
				Returns a list of sub-agents with their description and allowed tools.
				The data field will have the following format:
				```json
				[
				   {
				      "name": "sub-agent-1",
				      "description": "Description of sub-agent 1",
				      "allowed_tools": [
				         { "name": "tool-1", "description": "What tool-1 does" },
				         { "name": "tool-2", "description": "What tool-2 does" }
				      ]
				   }
				]
				""")
@RequiredArgsConstructor
public class SubagentListTool implements AnnotationDrivenTool<Void>
{
	public record ToolInfo(String name, String description)
	{
	}

	public record AgentInfo(String name, String description, List<ToolInfo> allowedTools)
	{
	}

	private final AgentService agentService;
	private final ToolRegistry toolRegistry;

	@Override
	public ToolCallResponse run(final Void params, final ToolCallContext ctx)
	{
		final List<AgentInfo> subagents = agentService.getSubagentAllowed()
		                                              .stream()
		                                              .map(agent -> new AgentInfo(
				                                              agent.getName(),
				                                              agent.getShortDescription(),
				                                              agent.getToolNames()
				                                                   .stream()
				                                                   .map(toolRegistry::getDefinition)
				                                                   .map(fd -> new ToolInfo(fd.name(), fd.description()))
				                                                   .toList()))
		                                              .toList();

		return ToolCallResponse.proceed(ToolResponse.ok(subagents), ctx);
	}
}
