package pl.latusikl.tasksolver.agent.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;

@Repository
public interface AgentInstanceRepository extends JpaRepository<AgentInstanceEntity, UUID>
{
	List<AgentInstanceEntity> findAllBySessionId(UUID sessionId);

	List<AgentInstanceEntity> findAllBySessionIdAndIsOrchestratorFalse(UUID sessionId);

	Optional<AgentInstanceEntity> findBySessionIdAndIsOrchestratorTrue(UUID sessionId);

	boolean existsBySessionIdAndIsOrchestratorTrue(UUID sessionId);

	List<AgentInstanceEntity> findAllBySessionIdAndState(UUID sessionId, AgentInstanceState state);

	List<AgentInstanceEntity> findAllBySessionIdAndStateAndIsOrchestrator(final UUID sessionId, final AgentInstanceState state, final Boolean isOrchestrator);
}
