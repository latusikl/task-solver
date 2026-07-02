package pl.latusikl.tasksolver.plan.entity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Entity
@Table(name = "plans", schema = "operator")
@NoArgsConstructor
public class PlanEntity
{
	@Builder
	public PlanEntity(final UUID agentInstanceId, final List<PlanStep> steps, final int currentStep, final int stepCount)
	{
		this.agentInstanceId = agentInstanceId;
		this.steps = steps;
		this.currentStep = currentStep;
		this.stepCount = stepCount;
	}

	@Id
	@Column(name = "agent_instance_id", nullable = false, updatable = false)
	private UUID agentInstanceId;

	@Column(name = "steps", nullable = false)
	@JdbcTypeCode(SqlTypes.JSON)
	private List<PlanStep> steps;

	@Column(name = "current_step", nullable = false)
	private int currentStep;

	@Column(name = "step_count", nullable = false)
	private int stepCount;

	@Column(name = "created_at", nullable = false, updatable = false)
	@CreationTimestamp
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	@UpdateTimestamp
	private Instant updatedAt;
}
