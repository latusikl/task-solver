package pl.latusikl.tasksolver.agent.converter;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pl.latusikl.tasksolver.agent.dto.AgentResponse;
import pl.latusikl.tasksolver.agent.entity.AgentEntity;

class AgentEntityToAgentResponseConverterTest
{
	private AgentEntityToAgentResponseConverter converter;

	@BeforeEach
	void setUp()
	{
		converter = new AgentEntityToAgentResponseConverter();
	}

	@Test
	void shouldMapAllFieldsWhenEntityIsFullyPopulated()
	{
		// given
		final UUID id = UUID.randomUUID();
		final Instant createdAt = Instant.parse("2024-01-15T10:00:00Z");
		final AgentEntity entity = AgentEntity.builder()
		                                      .id(id)
		                                      .name("test-agent")
		                                      .shortDescription("A test agent")
		                                      .systemPrompt("You are a test agent")
		                                      .toolNames(List.of("tool1", "tool2"))
		                                      .aiModel("gpt-4")
		                                      .operationsLimit(5)
		                                      .build();
		entity.setCreatedAt(createdAt);

		// when
		final AgentResponse result = converter.convert(entity);

		// then
		assertThat(result).isNotNull();
		assertThat(result.id()).isEqualTo(id);
		assertThat(result.name()).isEqualTo("test-agent");
		assertThat(result.shortDescription()).isEqualTo("A test agent");
		assertThat(result.toolNames()).containsExactly("tool1", "tool2");
		assertThat(result.aiModel()).isEqualTo("gpt-4");
		assertThat(result.operationsLimit()).isEqualTo(5);
		assertThat(result.createdAt()).isEqualTo(createdAt);
	}

	@Test
	void shouldHandleNullOptionalFieldsWithoutThrowingException()
	{
		// given
		final UUID id = UUID.randomUUID();
		final AgentEntity entity = AgentEntity.builder()
		                                      .id(id)
		                                      .name("minimal-agent")
		                                      .systemPrompt("prompt")
		                                      .build();

		// when
		final AgentResponse result = converter.convert(entity);

		// then
		assertThat(result).isNotNull();
		assertThat(result.id()).isEqualTo(id);
		assertThat(result.name()).isEqualTo("minimal-agent");
		assertThat(result.shortDescription()).isNull();
		assertThat(result.toolNames()).isNull();
		assertThat(result.aiModel()).isNull();
		assertThat(result.operationsLimit()).isNull();
		assertThat(result.createdAt()).isNull();
	}
}
