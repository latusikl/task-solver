package pl.latusikl.tasksolver.logging;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

import tools.jackson.databind.json.JsonMapper;

public interface AuditMsg
{
	JsonMapper JSON_MAPPER = JsonMapper.builder().build();

	AuditMsg title(final String title);

	AuditMsg line(final String line);

	AuditMsg sectionBreak();

	AuditMsg paramLine(final String paramName, @Nullable final Object paramValue);

	AuditMsg detailsParamLine(final String paramName, @Nullable final Object paramValue);

	AuditMsg agentInstanceParam(final String agentId);

	default AuditMsg agentInstanceParam(final UUID agentId)
	{
		return agentInstanceParam(agentId.toString());
	}

	AuditMsg agentParam(final String agentName);

	AuditMsg threadParam();

	AuditMsg statusLine(final String status);

	AuditMsg sessionParam(final String sessionId);

	default AuditMsg sessionParam(final UUID sessionId)
	{
		return sessionParam(sessionId.toString());
	}

	AuditMsg toolParam(final String toolName, final String toolId);

	String end();
}
