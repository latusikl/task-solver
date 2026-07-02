package pl.latusikl.tasksolver.agent.entity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "agents", schema = "operator")
@Data
@NoArgsConstructor
public class AgentEntity
{
	@Builder
	public AgentEntity(final UUID id, final String name, final String shortDescription, final String systemPrompt,
	                   final List<String> toolNames, final String aiModel, final Integer operationsLimit,
	                   final Boolean subagentAllowed)
	{
		this.id = id;
		this.name = name;
		this.shortDescription = shortDescription;
		this.systemPrompt = systemPrompt;
		this.toolNames = toolNames;
		this.aiModel = aiModel;
		this.operationsLimit = operationsLimit;
		this.subagentAllowed = subagentAllowed != null && subagentAllowed;
	}

	@Id
	@Column(nullable = false, updatable = false)
	@UuidGenerator
	private UUID id;

	@Column(nullable = false, unique = true, updatable = false)
	private String name;

	@Column(name = "short_description", nullable = false)
	private String shortDescription;

	@Column(name = "system_prompt", nullable = false)
	private String systemPrompt;

	@Column(name = "tool_names", nullable = false)
	@JdbcTypeCode(SqlTypes.ARRAY)
	private List<String> toolNames;

	@Column(name = "ai_model", nullable = false)
	private String aiModel;

	@Column(name = "operations_limit", nullable = false)
	private Integer operationsLimit;

	@Column(name = "subagent_allowed", nullable = false)
	private Boolean subagentAllowed = false;

	@Column(name = "created_at", nullable = false, updatable = false)
	@CreationTimestamp
	private Instant createdAt;
}
