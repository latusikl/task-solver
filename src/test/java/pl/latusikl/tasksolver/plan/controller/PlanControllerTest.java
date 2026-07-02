package pl.latusikl.tasksolver.plan.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import pl.latusikl.tasksolver.agent.converter.AgentDefinitionToAgentEntityConverter;
import pl.latusikl.tasksolver.plan.dto.PlanDto;
import pl.latusikl.tasksolver.plan.dto.PlanStatus;
import pl.latusikl.tasksolver.plan.dto.PlanStepDto;
import pl.latusikl.tasksolver.plan.dto.PlanStepStatus;
import pl.latusikl.tasksolver.plan.exception.PlanNotFoundException;
import pl.latusikl.tasksolver.plan.service.PlanService;

@WebMvcTest(value = PlanController.class, excludeFilters = @ComponentScan.Filter(
		type = FilterType.ASSIGNABLE_TYPE,
		classes = AgentDefinitionToAgentEntityConverter.class
))
class PlanControllerTest
{
	@MockitoBean
	private PlanService planService;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void shouldReturnPlanDtoWhenReadCalledOnExistingPlan() throws Exception
	{
		// given
		final UUID instanceId = UUID.randomUUID();
		final PlanDto dto = new PlanDto(instanceId,
				List.of(new PlanStepDto(0, "first", PlanStepStatus.DONE),
						new PlanStepDto(1, "second", PlanStepStatus.IN_PROGRESS),
						new PlanStepDto(2, "third", PlanStepStatus.PENDING)),
				2, 3, PlanStatus.IN_PROGRESS, Instant.parse("2026-06-18T12:00:00Z"));
		when(planService.read(instanceId)).thenReturn(dto);

		// when / then
		mockMvc.perform(get("/plans/{id}", instanceId))
		       .andExpect(status().isOk())
		       .andExpect(jsonPath("$.agentInstanceId").value(instanceId.toString()))
		       .andExpect(jsonPath("$.currentStep").value(2))
		       .andExpect(jsonPath("$.stepCount").value(3))
		       .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
		       .andExpect(jsonPath("$.steps[0].status").value("DONE"))
		       .andExpect(jsonPath("$.steps[1].status").value("IN_PROGRESS"))
		       .andExpect(jsonPath("$.steps[2].status").value("PENDING"));
	}

	@Test
	void shouldReturn404WhenReadCalledForMissingPlan() throws Exception
	{
		// given
		final UUID instanceId = UUID.randomUUID();
		when(planService.read(instanceId)).thenThrow(new PlanNotFoundException(instanceId));

		// when / then
		mockMvc.perform(get("/plans/{id}", instanceId))
		       .andExpect(status().isNotFound());
	}
}
