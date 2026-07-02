package pl.latusikl.tasksolver.workflow.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import jakarta.annotation.Nullable;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.agent.dto.AgentInstanceCreationDto;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.service.AgentService;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceService;
import pl.latusikl.tasksolver.logging.AuditLogger;
import pl.latusikl.tasksolver.workflow.dto.OrchestratedSession;
import pl.latusikl.tasksolver.workflow.entity.SessionEntity;
import pl.latusikl.tasksolver.workflow.entity.SessionState;
import pl.latusikl.tasksolver.workflow.exception.SessionNotFoundException;
import pl.latusikl.tasksolver.workflow.repository.SessionRepository;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService
{
	private final SessionRepository sessionRepository;
	private final AgentService agentService;
	private final AgentInstanceService agentInstanceService;
	private final AuditLogger auditLogger;

	@Transactional
	public OrchestratedSession createWithOrchestrator(final String orchestratorAgent)
	{
		final SessionEntity savedSession = sessionRepository.save(SessionEntity.builder().build());

		final AgentInstanceCreationDto orchestratorCreationDto = AgentInstanceCreationDto.builder()
		                                                                                 .sessionId(savedSession.getId())
		                                                                                 .agentId(agentService.getByName(orchestratorAgent).getId())
		                                                                                 .isOrchestrator(true)
		                                                                                 .build();

		final AgentInstanceEntity orchestrator = agentInstanceService.create(orchestratorCreationDto);

		return OrchestratedSession.builder()
		                          .session(savedSession)
		                          .orchestrator(orchestrator)
		                          .build();
	}

	public SessionEntity create()
	{
		final SessionEntity session = SessionEntity.builder().build();
		final SessionEntity savedSession = sessionRepository.save(session);
		auditLogger.sessionCreated(savedSession.getId().toString(), null, null);
		return savedSession;
	}

	public SessionEntity get(final UUID sessionId)
	{
		return sessionRepository.findById(sessionId)
		                        .orElseThrow(() -> new SessionNotFoundException(sessionId));
	}

	public OrchestratedSession getSessionWithOrchestrator(final UUID sessionId)
	{
		final SessionEntity session = sessionRepository.findById(sessionId)
		                                               .orElseThrow(() -> new SessionNotFoundException(
				                                               "Session not found: " + sessionId));

		final AgentInstanceEntity orchestrator = agentInstanceService.getOrchestratorForSession(sessionId);

		return OrchestratedSession.builder()
		                          .session(session)
		                          .orchestrator(orchestrator)
		                          .build();

	}

	public void stop(final UUID sessionId)
	{
		stop(sessionId, null);
	}

	public void stop(final UUID sessionId, @Nullable final String reason)
	{
		final Optional<SessionEntity> sessionOpt = sessionRepository.findById(sessionId);
		if (sessionOpt.isEmpty())
		{
			log.warn("Attempted to stop non-existent session: {}. Reason: {}", sessionId, reason);
			return;
		}

		final String reasonWithFallback = StringUtils.hasText(reason) ? reason : "Session stopped. Stopping subagents immediately.";

		agentInstanceService.terminateAllSubagentsForSession(sessionId, reasonWithFallback);
		agentInstanceService.stopOrchestratorAgent(sessionId, reasonWithFallback);

		final SessionEntity session = sessionOpt.get();
		session.setState(SessionState.STOP);
		sessionRepository.save(session);

		log.info("Stopped session: '{}'. Reason: '{}'", sessionId, reasonWithFallback);
	}
}
