package pl.latusikl.tasksolver.tools.api.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ToolResponse(String message, Object data, String error, boolean success)
{
	public static ToolResponse err(final String message)
	{
		return new ToolResponse(null, null, message, false);
	}

	public static ToolResponse err(final String message, final Object data)
	{
		return new ToolResponse(null, data, message, false);
	}

	public static ToolResponse ok(final String message)
	{
		return new ToolResponse(message, null, null, true);
	}

	public static ToolResponse ok(final Object data)
	{
		return new ToolResponse(null, data, null, true);
	}

	public static ToolResponse ok(final String message, final Object data)
	{
		return new ToolResponse(message, data, null, true);
	}
}
