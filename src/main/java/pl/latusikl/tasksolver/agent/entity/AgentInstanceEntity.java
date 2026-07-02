package pl.latusikl.tasksolver.agent.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import pl.latusikl.tasksolver.workflow.entity.MessageEntity;
import pl.latusikl.tasksolver.workflow.entity.SessionEntity;

@Table(name = "agent_instances", schema = "operator")
@Entity
@Data
@NoArgsConstructor
public class AgentInstanceEntity
{
	@Builder
	public AgentInstanceEntity(final UUID id, final UUID sessionId, final UUID agentId, final AgentInstanceState state,
	                           final String systemPrompt, final Boolean isOrchestrator, final String agentName)
	{
		this.id = id;
		this.sessionId = sessionId;
		this.agentId = agentId;
		this.state = state;
		this.isOrchestrator = isOrchestrator != null ? isOrchestrator : false;
		this.systemPrompt = systemPrompt;
		this.agentName = agentName;
	}

	@Id
	@Column(nullable = false, updatable = false)
	@UuidGenerator
	private UUID id;

	@Column(name = "session_id", nullable = false, updatable = false)
	private UUID sessionId;

	@Column(name = "agent_id", nullable = false, updatable = false)
	private UUID agentId;

	@Column(name = "agent_name", nullable = false, updatable = false)
	private String agentName;

	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private AgentInstanceState state;

	@Column(name = "system_prompt", nullable = false)
	private String systemPrompt;

	@Column(name = "tool_calls_counter", nullable = false)
	private Integer toolCallsCounter = 0;

	@Column(name = "finish_reason")
	private String finishReason;

	@Column(name = "is_orchestrator", nullable = false)
	private boolean isOrchestrator = false;

	@Column(name = "created_at", nullable = false, updatable = false)
	@CreationTimestamp
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	@UpdateTimestamp
	private Instant updatedAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "session_id", insertable = false, updatable = false)
	private SessionEntity session;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "agent_id", insertable = false, updatable = false)
	private AgentEntity agent;

	@OneToMany(fetch = FetchType.LAZY, mappedBy = "agentInstance", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<MessageEntity> messages = new ArrayList<>();
}
