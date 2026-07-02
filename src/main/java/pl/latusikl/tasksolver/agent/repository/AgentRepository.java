package pl.latusikl.tasksolver.agent.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pl.latusikl.tasksolver.agent.entity.AgentEntity;

@Repository
public interface AgentRepository extends JpaRepository<AgentEntity, UUID>
{
	Optional<AgentEntity> findByName(String name);

	boolean existsByName(String name);

	List<AgentEntity> findAgentEntitiesBySubagentAllowed(Boolean subagentAllowed);
}
