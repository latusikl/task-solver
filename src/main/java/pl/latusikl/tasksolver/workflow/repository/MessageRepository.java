package pl.latusikl.tasksolver.workflow.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pl.latusikl.tasksolver.workflow.entity.MessageEntity;

@Repository
public interface MessageRepository extends JpaRepository<MessageEntity, UUID>
{
	List<MessageEntity> findAllBySessionIdOrderByCreatedAt(UUID sessionId);

	List<MessageEntity> findAllByAgentInstanceIdOrderByCreatedAt(UUID agentInstanceId);
}
