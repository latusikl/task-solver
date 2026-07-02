package pl.latusikl.tasksolver.tools.impl.common;

import jakarta.validation.constraints.NotBlank;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;

@FunctionTool(
		name = "ask-user-question",
		summary = "Ask a question to the user",
		description = """
				Allow to ask user for additional information
				Use this tool when:
				- You need information that only the user can provide
				- Information you currently have are ambiguous and you clarification to proceed
				""",
		paramsClass = AskUserQuestionTool.Params.class
)
public class AskUserQuestionTool implements AnnotationDrivenTool<AskUserQuestionTool.Params>
{
	public static class Params
	{
		@NotBlank(message = "Question must be provided.")
		@ToolParam(description = "The question to present to the user. Must be specific and self-contained.")
		public String question;
	}

	@Override
	public ToolCallResponse run(final Params params, final ToolCallContext ctx)
	{
		return ToolCallResponse.stop(ToolResponse.ok(params.question, null), ctx);
	}
}
