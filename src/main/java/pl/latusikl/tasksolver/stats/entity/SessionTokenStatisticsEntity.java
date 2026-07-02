package pl.latusikl.tasksolver.stats.entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;
import pl.latusikl.tasksolver.workflow.entity.SessionEntity;

@Data
@NoArgsConstructor
@Entity
@Table(name = "session_token_statistics", schema = "operator")
public class SessionTokenStatisticsEntity
{
	public SessionTokenStatisticsEntity(final UUID sessionId)
	{
		this.sessionId = sessionId;
	}

	@Id
	@Column(name = "session_id", nullable = false, updatable = false)
	private UUID sessionId;

	@Column(name = "total_input_tokens", nullable = false)
	private Integer totalInputTokens = 0;

	@Column(name = "total_output_tokens", nullable = false)
	private Integer totalOutputTokens = 0;

	@Column(name = "total_tokens", nullable = false)
	private Integer totalTokens = 0;

	@Column(name = "api_call_count", nullable = false)
	private Integer apiCallCount = 0;

	@Column(name = "created_at", nullable = false, updatable = false)
	@CreationTimestamp
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	@UpdateTimestamp
	private Instant updatedAt;

	@OneToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "session_id", insertable = false, updatable = false)
	private SessionEntity session;
}
