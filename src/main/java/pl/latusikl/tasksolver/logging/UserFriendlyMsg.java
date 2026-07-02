package pl.latusikl.tasksolver.logging;

import org.jspecify.annotations.Nullable;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class UserFriendlyMsg implements AuditMsg
{
	private static final int STRING_PARAM_TRUNC_LIMIT = 500;

	private static final String MSG_START = "\n╔══════════════════════════════════════════════════════════════════════════════\n";
	private static final String MSG_TITLE_END = "╠══════════════════════════════════════════════════════════════════════════════\n";
	private static final String MSG_BREAK = "╠──────────────────────────────────────────────────────────────────────────────\n";
	private static final String MSG_END = "╚══════════════════════════════════════════════════════════════════════════════";
	private static final String MSG_LINE_START = "║ ";
	private static final String LINE_BREAK = "\n";

	private final StringBuilder msgBuilder;
	private final boolean isShowDetails;

	public UserFriendlyMsg(final boolean isShowDetails)
	{
		this.msgBuilder = new StringBuilder();
		this.msgBuilder.append(MSG_START);
		this.isShowDetails = isShowDetails;
	}

	@Override
	public String end()
	{
		return msgBuilder.append(MSG_END).toString();
	}

	@Override
	public AuditMsg line(final String line)
	{
		msgBuilder.append(MSG_LINE_START)
		          .append(line)
		          .append(LINE_BREAK);
		return this;
	}

	@Override
	public AuditMsg title(final String title)
	{
		msgBuilder.append(MSG_LINE_START)
		          .append(title)
		          .append(LINE_BREAK)
		          .append(MSG_TITLE_END);
		return this;
	}

	@Override
	public AuditMsg sectionBreak()
	{
		msgBuilder.append(MSG_BREAK);
		return this;
	}

	@Override
	public AuditMsg paramLine(final String paramName, final Object paramValue)
	{
		msgBuilder.append(MSG_LINE_START)
		          .append(paramName)
		          .append(": ")
		          .append(formatData(paramValue))
		          .append(LINE_BREAK);
		return this;
	}

	@Override
	public AuditMsg detailsParamLine(final String paramName, final @Nullable Object paramValue)
	{
		if (isShowDetails)
		{
			return paramLine(paramName, paramValue);
		}
		return this;
	}

	@Override
	public AuditMsg agentInstanceParam(final String agentId)
	{
		msgBuilder.append(MSG_LINE_START)
		          .append("Agent Instance ID: ")
		          .append(agentId)
		          .append(LINE_BREAK);
		return this;
	}

	@Override
	public AuditMsg agentParam(final String agentName)
	{
		msgBuilder.append(MSG_LINE_START)
		          .append("Agent: ")
		          .append(agentName)
		          .append(LINE_BREAK);
		return this;
	}

	@Override
	public AuditMsg threadParam()
	{
		msgBuilder.append(MSG_LINE_START)
		          .append("Thread: ")
		          .append(Thread.currentThread().getName())
		          .append(LINE_BREAK);
		return this;
	}

	@Override
	public AuditMsg statusLine(final String status)
	{
		msgBuilder.append(MSG_LINE_START)
		          .append("Status: ")
		          .append(status)
		          .append(LINE_BREAK);
		return this;
	}

	public AuditMsg sessionParam(final String sessionId)
	{
		msgBuilder.append(MSG_LINE_START)
		          .append("Session ID: ")
		          .append(sessionId)
		          .append(LINE_BREAK);
		return this;
	}

	public AuditMsg toolParam(final String toolName, final String toolId)
	{
		msgBuilder.append(MSG_LINE_START)
		          .append("Tool: ")
		          .append(toolName)
		          .append(" (ID: ")
		          .append(toolId)
		          .append(")")
		          .append(LINE_BREAK);
		return this;
	}

	private String formatData(final Object data)
	{
		if (data == null)
		{
			return "[empty]";
		}
		else if (data instanceof final String dataStr)
		{
			return truncateString(dataStr);
		}
		else
		{
			return truncateString(toJsonString(data));
		}
	}

	private static String truncateString(final String dataStr)
	{
		if (dataStr.length() > STRING_PARAM_TRUNC_LIMIT)
		{
			return dataStr.substring(0,
					STRING_PARAM_TRUNC_LIMIT) + "... [truncated, total length: " + dataStr.length() + " chars]";
		}
		return dataStr;
	}

	private String toJsonString(final Object data)
	{
		try
		{
			return JSON_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(data);
		}
		catch (final Exception e)
		{
			log.info("Failed to serialize data for audit log!", e);
			return data.toString();
		}
	}
}
