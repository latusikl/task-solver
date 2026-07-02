package pl.latusikl.tasksolver.stats.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pl.latusikl.tasksolver.stats.entity.SessionTokenStatisticsEntity;

@Repository
public interface SessionTokenStatisticsRepository extends JpaRepository<SessionTokenStatisticsEntity, UUID>
{
}
