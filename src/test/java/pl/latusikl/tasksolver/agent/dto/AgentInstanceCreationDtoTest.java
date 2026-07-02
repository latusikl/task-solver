package pl.latusikl.tasksolver.agent.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

class AgentInstanceCreationDtoTest
{
	private static Validator validator;

	@BeforeAll
	static void setUp()
	{
		validator = Validation.buildDefaultValidatorFactory().getValidator();
	}

	@Test
	void shouldPassValidation_whenAllRequiredFieldsProvided()
	{
		final var dto = AgentInstanceCreationDto.builder()
		                                        .sessionId(UUID.randomUUID())
		                                        .agentId(UUID.randomUUID())
		                                        .isOrchestrator(false)
		                                        .build();

		final Set<ConstraintViolation<AgentInstanceCreationDto>> violations = validator.validate(dto);

		assertTrue(violations.isEmpty());
	}

	@Test
	void shouldPassValidation_whenIsOrchestratorIsNull()
	{
		final var dto = AgentInstanceCreationDto.builder()
		                                        .sessionId(UUID.randomUUID())
		                                        .agentId(UUID.randomUUID())
		                                        .build();

		final Set<ConstraintViolation<AgentInstanceCreationDto>> violations = validator.validate(dto);

		assertTrue(violations.isEmpty());
	}

	@Test
	void shouldFailValidation_whenSessionIdIsNull()
	{
		final var dto = AgentInstanceCreationDto.builder()
		                                        .agentId(UUID.randomUUID())
		                                        .build();

		final Set<ConstraintViolation<AgentInstanceCreationDto>> violations = validator.validate(dto);

		assertEquals(1, violations.size());
		assertEquals("sessionId", violations.iterator().next().getPropertyPath().toString());
	}

	@Test
	void shouldFailValidation_whenAgentIdIsNull()
	{
		final var dto = AgentInstanceCreationDto.builder()
		                                        .sessionId(UUID.randomUUID())
		                                        .build();

		final Set<ConstraintViolation<AgentInstanceCreationDto>> violations = validator.validate(dto);

		assertEquals(1, violations.size());
		assertEquals("agentId", violations.iterator().next().getPropertyPath().toString());
	}
}
