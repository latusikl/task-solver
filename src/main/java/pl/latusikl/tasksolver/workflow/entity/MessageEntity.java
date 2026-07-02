package pl.latusikl.tasksolver.workflow.entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.workflow.msg.BaseMsg;

@Table(name = "messages", schema = "operator")
@Entity
@Data
@NoArgsConstructor
public class MessageEntity
{
	@Builder
	public MessageEntity(final UUID id, final UUID sessionId, final UUID agentInstanceId, final BaseMsg content)
	{
		this.id = id;
		this.sessionId = sessionId;
		this.agentInstanceId = agentInstanceId;
		this.content = content;
	}

	@Id
	@Column(nullable = false, updatable = false)
	@UuidGenerator
	private UUID id;

	@Column(name = "session_id", nullable = false, updatable = false)
	private UUID sessionId;

	@Column(name = "agent_instance_id", nullable = false, updatable = false)
	private UUID agentInstanceId;

	@Column(nullable = false, updatable = false, columnDefinition = "json")
	@JdbcTypeCode(SqlTypes.JSON)
	private BaseMsg content;

	@Column(name = "created_at", nullable = false, updatable = false)
	@CreationTimestamp
	private Instant createdAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "session_id", insertable = false, updatable = false)
	private SessionEntity session;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "agent_instance_id", insertable = false, updatable = false)
	private AgentInstanceEntity agentInstance;
}
