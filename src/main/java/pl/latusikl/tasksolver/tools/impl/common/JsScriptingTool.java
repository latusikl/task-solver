package pl.latusikl.tasksolver.tools.impl.common;

import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.scripting.JsScriptService;
import pl.latusikl.tasksolver.scripting.ScriptExecutionResult;
import pl.latusikl.tasksolver.scripting.ScriptingException;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;
import pl.latusikl.tasksolver.tools.impl.dto.JsScriptToolResultDto;

@Slf4j
@FunctionTool(
		name = "js-script-run",
		summary = "Run scripts written in JavaScript",
		description = """
				Allows to run the scripts written in the JavaScript.
				ECMAScript support only. It does not emulate either a browser or Node.js environment.
				Script content is wrapped in the IIFE (Immediately Invoked Function Expression).
				The provided content should be a valid function body.
				For example:
				```js
				const val1 = 1;
				const val2 = 2;
				return val1 + val2;
				```
				## Returned data
				{
					"result": "Here last expression or the explicitly returned value",
					"stdout": "Here everything written to stdout during execution",
					"stderr": "Here everything written to stderr during execution",
					"stdoutTruncated": "true if stdout was truncated, false otherwise",
					"stderrTruncated": "true if stderr was truncated, false otherwise"
				}
				"""
		, paramsClass = JsScriptingTool.Params.class
)
@RequiredArgsConstructor
public class JsScriptingTool implements AnnotationDrivenTool<JsScriptingTool.Params>
{
	private final JsScriptService jsScriptService;

	public static class Params
	{
		@NotBlank(message = "Script content must be provided!")
		@ToolParam(description = "Content of the script that will be wrapped in IIFE")
		public String scriptContent;
	}


	@Override
	public ToolCallResponse run(final Params params, final ToolCallContext ctx)
	{
		try
		{
			final ScriptExecutionResult result = jsScriptService.run(params.scriptContent, ctx.toolCallId());
			final JsScriptToolResultDto dto = new JsScriptToolResultDto(result.result().orElse(null), result.stdout(), result.stderr(),
					result.stdoutTruncated(), result.stderrTruncated());
			return ToolCallResponse.proceed(ToolResponse.ok("Script executed successfully", dto), ctx);
		}
		catch (final ScriptingException ex)
		{
			log.warn("Script execution failed: {}", ex.getMessage());
			final JsScriptToolResultDto dto = new JsScriptToolResultDto(null, ex.getCapturedStdout(), ex.getCapturedStderr(),
					ex.isStdoutTruncated(), ex.isStderrTruncated());
			return ToolCallResponse.proceed(ToolResponse.err(ex.getMessage(), dto), ctx);
		}
	}

}
