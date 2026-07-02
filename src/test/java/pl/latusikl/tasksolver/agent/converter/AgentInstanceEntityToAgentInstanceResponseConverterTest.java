package pl.latusikl.tasksolver.agent.converter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import pl.latusikl.tasksolver.agent.dto.AgentInstanceResponse;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceState;
import pl.latusikl.tasksolver.agent.service.AgentService;

@ExtendWith(MockitoExtension.class)
class AgentInstanceEntityToAgentInstanceResponseConverterTest
{
	@Mock
	private AgentService agentService;

	@InjectMocks
	private AgInEntityToAgInResponseMapper converter;

	@Test
	void shouldMapAllFieldsWhenEntityIsFullyPopulated()
	{
		// given
		final UUID id = UUID.randomUUID();
		final UUID sessionId = UUID.randomUUID();
		final UUID agentId = UUID.randomUUID();
		final Instant createdAt = Instant.parse("2024-03-10T08:30:00Z");

		final AgentInstanceEntity entity = AgentInstanceEntity.builder()
		                                                      .id(id)
		                                                      .sessionId(sessionId)
		                                                      .agentId(agentId)
		                                                      .state(AgentInstanceState.RUNNING)
		                                                      .isOrchestrator(true)
		                                                      .systemPrompt("prompt")
		                                                      .agentName("irrelevant")
		                                                      .build();
		entity.setToolCallsCounter(3);
		entity.setFinishReason("some error");
		entity.setCreatedAt(createdAt);

		when(agentService.getAgentName(agentId)).thenReturn("my-agent");

		// when
		final AgentInstanceResponse result = converter.convert(entity);

		// then
		assertThat(result).isNotNull();
		assertThat(result.id()).isEqualTo(id);
		assertThat(result.sessionId()).isEqualTo(sessionId);
		assertThat(result.agentId()).isEqualTo(agentId);
		assertThat(result.agentName()).isEqualTo("my-agent");
		assertThat(result.isOrchestrator()).isTrue();
		assertThat(result.state()).isEqualTo(AgentInstanceState.RUNNING);
		assertThat(result.toolCallsCounter()).isEqualTo(3);
		assertThat(result.finishReason()).isEqualTo("some error");
		assertThat(result.createdAt()).isEqualTo(createdAt);
	}

	@Test
	void shouldHandleNullableFieldsWithoutThrowingException()
	{
		// given
		final UUID id = UUID.randomUUID();
		final UUID sessionId = UUID.randomUUID();
		final UUID agentId = UUID.randomUUID();

		final AgentInstanceEntity entity = AgentInstanceEntity.builder()
		                                                      .id(id)
		                                                      .sessionId(sessionId)
		                                                      .agentId(agentId)
		                                                      .state(AgentInstanceState.NEW)
		                                                      .isOrchestrator(false)
		                                                      .systemPrompt("prompt")
		                                                      .agentName("irrelevant")
		                                                      .build();

		when(agentService.getAgentName(agentId)).thenReturn("my-agent");

		// when
		final AgentInstanceResponse result = converter.convert(entity);

		// then
		assertThat(result).isNotNull();
		assertThat(result.id()).isEqualTo(id);
		assertThat(result.agentName()).isEqualTo("my-agent");
		assertThat(result.state()).isEqualTo(AgentInstanceState.NEW);
		assertThat(result.finishReason()).isNull();
		assertThat(result.createdAt()).isNull();
	}
}
