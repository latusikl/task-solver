package pl.latusikl.tasksolver.plan.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import pl.latusikl.tasksolver.plan.entity.PlanEntity;

public interface PlanRepository extends JpaRepository<PlanEntity, UUID>
{
}
