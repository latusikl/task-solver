package pl.latusikl.tasksolver.logging;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!dev")
public class SilentAuditLogger extends AbstractAuditLogger
{
	private static final AuditMsg NO_OP_MSG = new NoOpMsg();

	@Override
	protected AuditMsg buildMessage()
	{
		return NO_OP_MSG;
	}

	@Override
	protected void emit(final String formattedMessage)
	{
		// intentionally silent in non-dev profiles
	}

	private static final class NoOpMsg implements AuditMsg
	{
		@Override public AuditMsg title(final String title) { return this; }
		@Override public AuditMsg line(final String line) { return this; }
		@Override public AuditMsg sectionBreak() { return this; }
		@Override public AuditMsg paramLine(final String paramName, final Object paramValue) { return this; }
		@Override public AuditMsg detailsParamLine(final String paramName, final Object paramValue) { return this; }
		@Override public AuditMsg agentInstanceParam(final String agentId) { return this; }
		@Override public AuditMsg agentParam(final String agentName) { return this; }
		@Override public AuditMsg threadParam() { return this; }
		@Override public AuditMsg statusLine(final String status) { return this; }
		@Override public AuditMsg sessionParam(final String sessionId) { return this; }
		@Override public AuditMsg toolParam(final String toolName, final String toolId) { return this; }
		@Override public String end() { return ""; }
	}
}
