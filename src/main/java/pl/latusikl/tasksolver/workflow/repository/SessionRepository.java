package pl.latusikl.tasksolver.workflow.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pl.latusikl.tasksolver.workflow.entity.SessionEntity;

@Repository
public interface SessionRepository extends JpaRepository<SessionEntity, UUID>
{
}
