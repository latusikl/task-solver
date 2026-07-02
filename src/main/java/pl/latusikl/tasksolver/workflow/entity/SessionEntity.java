package pl.latusikl.tasksolver.workflow.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;

@Entity
@Table(name = "sessions", schema = "operator")
@Getter
@Setter
@ToString
@EqualsAndHashCode
@NoArgsConstructor
public class SessionEntity
{

	@Builder
	public SessionEntity(final UUID id, final SessionState state)
	{
		this.id = id;
		if (state == null)
		{
			this.state = SessionState.NEW;
		}
	}

	@Id
	@Column(nullable = false, updatable = false)
	@UuidGenerator
	private UUID id;

	@Column(name = "created_at", nullable = false, updatable = false)
	@CreationTimestamp
	private Instant createdAt;

	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private SessionState state;

	@OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<AgentInstanceEntity> agentInstances = new ArrayList<>();

	@OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<MessageEntity> messages = new ArrayList<>();
}
