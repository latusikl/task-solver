package pl.latusikl.tasksolver.logging;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@Profile("dev")
public class UserFriendlyAuditLogger extends AbstractAuditLogger
{
	@Override
	protected AuditMsg buildMessage()
	{
		return new UserFriendlyMsg(true);
	}

	@Override
	protected void emit(final String formattedMessage)
	{
		log.info(formattedMessage);
	}
}
