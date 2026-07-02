package pl.latusikl.tasksolver.agent.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import pl.latusikl.tasksolver.agent.converter.AgentDefinitionToAgentEntityConverter;
import pl.latusikl.tasksolver.agent.entity.AgentEntity;
import pl.latusikl.tasksolver.agent.exception.AgentNotFoundException;
import pl.latusikl.tasksolver.agent.service.AgentService;

@WebMvcTest(value = AgentController.class, excludeFilters = @ComponentScan.Filter(
		type = FilterType.ASSIGNABLE_TYPE,
		classes = AgentDefinitionToAgentEntityConverter.class
))
class AgentControllerTest
{
	@MockitoBean
	private AgentService agentService;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void shouldReturnOkWithAgentListWhenAgentsExist() throws Exception
	{
		// given
		final UUID agentId = UUID.randomUUID();
		final AgentEntity agentEntity = AgentEntity.builder().id(agentId).name("test-agent").build();

		when(agentService.getAll()).thenReturn(List.of(agentEntity));

		// when / then
		mockMvc.perform(get("/agents"))
		       .andExpect(status().isOk())
		       .andExpect(jsonPath("$[0].id").value(agentId.toString()))
		       .andExpect(jsonPath("$[0].name").value("test-agent"));
	}

	@Test
	void shouldReturnEmptyListWhenNoAgentsExist() throws Exception
	{
		// given
		when(agentService.getAll()).thenReturn(List.of());

		// when / then
		mockMvc.perform(get("/agents"))
		       .andExpect(status().isOk())
		       .andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void shouldReturnOkWhenAgentExistsById() throws Exception
	{
		// given
		final UUID agentId = UUID.randomUUID();
		final String agentName = "my-agent";
		final AgentEntity agentEntity = AgentEntity.builder().id(agentId).name(agentName).build();

		when(agentService.getById(agentId)).thenReturn(agentEntity);

		// when / then
		mockMvc.perform(get("/agents/{id}", agentId))
		       .andExpect(status().isOk())
		       .andExpect(jsonPath("$.id").value(agentId.toString()))
		       .andExpect(jsonPath("$.name").value(agentName));
	}

	@Test
	void shouldReturn404WhenAgentNotFoundById() throws Exception
	{
		// given
		final UUID agentId = UUID.randomUUID();
		when(agentService.getById(agentId)).thenThrow(new AgentNotFoundException(agentId));

		// when / then
		mockMvc.perform(get("/agents/{id}", agentId))
		       .andExpect(status().isNotFound());
	}

	@Test
	void shouldReturn201WhenCreatingValidAgent() throws Exception
	{
		// given
		final UUID agentId = UUID.randomUUID();
		final AgentEntity savedEntity = AgentEntity.builder().id(agentId).name("new-agent").build();

		when(agentService.createAgent(any())).thenReturn(savedEntity);

		// when / then
		mockMvc.perform(post("/agents")
				       .contentType(MediaType.APPLICATION_JSON)
				       .content("""
						       {
						           "name": "new-agent",
						           "short_description": "A test agent",
						           "tool_names": ["tool-a"],
						           "ai_model": "gpt-4o"
						       }
						       """))
		       .andExpect(status().isCreated())
		       .andExpect(jsonPath("$.id").value(agentId.toString()))
		       .andExpect(jsonPath("$.name").value("new-agent"));
	}

	@Test
	void shouldReturn400WhenCreatingAgentWithMissingRequiredField() throws Exception
	{
		// given — body is missing required "tool_names" field

		// when / then
		mockMvc.perform(post("/agents")
				       .contentType(MediaType.APPLICATION_JSON)
				       .content("""
						       {
						           "name": "new-agent",
						           "short_description": "A test agent",
						           "ai_model": "gpt-4o"
						       }
						       """))
		       .andExpect(status().isBadRequest());

		verifyNoInteractions(agentService);
	}
}
