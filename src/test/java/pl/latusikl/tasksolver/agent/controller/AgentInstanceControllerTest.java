package pl.latusikl.tasksolver.agent.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import pl.latusikl.tasksolver.agent.converter.AgInEntityToAgInResponseMapper;
import pl.latusikl.tasksolver.agent.converter.AgentDefinitionToAgentEntityConverter;
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.exception.AgentDefinitionInvalidException;
import pl.latusikl.tasksolver.agent.exception.AgentInstanceNotFoundException;
import pl.latusikl.tasksolver.agent.service.AgentService;
import pl.latusikl.tasksolver.agent.service.instance.AgentInstanceService;

@WebMvcTest(value = AgentInstanceController.class, excludeFilters = @ComponentScan.Filter(
		type = FilterType.ASSIGNABLE_TYPE,
		classes = AgentDefinitionToAgentEntityConverter.class
))
@Import(AgInEntityToAgInResponseMapper.class)
class AgentInstanceControllerTest
{
	@MockitoBean
	private AgentInstanceService agentInstanceService;

	@MockitoBean
	private AgentService agentService;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void shouldReturn201WhenCreatingValidAgentInstance() throws Exception
	{
		// given
		final UUID instanceId = UUID.randomUUID();
		final UUID sessionId = UUID.randomUUID();
		final UUID agentId = UUID.randomUUID();
		final AgentInstanceEntity savedEntity = AgentInstanceEntity.builder()
		                                                           .id(instanceId)
		                                                           .sessionId(sessionId)
		                                                           .agentId(agentId)
		                                                           .build();

		when(agentInstanceService.create(any())).thenReturn(savedEntity);
		when(agentService.getAgentName(agentId)).thenReturn("test-agent");

		// when / then
		mockMvc.perform(post("/agent-instances")
				       .contentType(MediaType.APPLICATION_JSON)
				       .content("""
						       {
						           "session_id": "%s",
						           "agent_id": "%s"
						       }
						       """.formatted(sessionId, agentId)))
		       .andExpect(status().isCreated())
		       .andExpect(jsonPath("$.id").value(instanceId.toString()))
		       .andExpect(jsonPath("$.session_id").value(sessionId.toString()))
		       .andExpect(jsonPath("$.agent_id").value(agentId.toString()))
		       .andExpect(jsonPath("$.agent_name").value("test-agent"));
	}

	@Test
	void shouldReturn400WhenCreatingInstanceWithMissingSessionId() throws Exception
	{
		// given — body is missing required "session_id" field

		// when / then
		mockMvc.perform(post("/agent-instances")
				       .contentType(MediaType.APPLICATION_JSON)
				       .content("""
						       {
						           "agent_id": "%s"
						       }
						       """.formatted(UUID.randomUUID())))
		       .andExpect(status().isBadRequest());

		verifyNoInteractions(agentInstanceService);
	}

	@Test
	void shouldReturn400WhenAgentDefinitionIsInvalid() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final UUID agentId = UUID.randomUUID();

		when(agentInstanceService.create(any()))
				.thenThrow(new AgentDefinitionInvalidException("Orchestrator already exist for this session: " + sessionId));

		// when / then
		mockMvc.perform(post("/agent-instances")
				       .contentType(MediaType.APPLICATION_JSON)
				       .content("""
						       {
						           "session_id": "%s",
						           "agent_id": "%s",
						           "is_orchestrator": true
						       }
						       """.formatted(sessionId, agentId)))
		       .andExpect(status().isBadRequest());
	}

	@Test
	void shouldReturnOkWhenInstanceExistsById() throws Exception
	{
		// given
		final UUID instanceId = UUID.randomUUID();
		final AgentInstanceEntity entity = AgentInstanceEntity.builder().id(instanceId).build();

		when(agentInstanceService.getById(instanceId)).thenReturn(entity);

		// when / then
		mockMvc.perform(get("/agent-instances/{id}", instanceId))
		       .andExpect(status().isOk())
		       .andExpect(jsonPath("$.id").value(instanceId.toString()));
	}

	@Test
	void shouldReturn404WhenInstanceNotFound() throws Exception
	{
		// given
		final UUID instanceId = UUID.randomUUID();

		when(agentInstanceService.getById(instanceId)).thenThrow(new AgentInstanceNotFoundException(instanceId));

		// when / then
		mockMvc.perform(get("/agent-instances/{id}", instanceId))
		       .andExpect(status().isNotFound());
	}

	@Test
	void shouldReturnOkWhenTerminatingExistingInstance() throws Exception
	{
		// given
		final UUID instanceId = UUID.randomUUID();
		final AgentInstanceEntity entity = AgentInstanceEntity.builder().id(instanceId).build();

		when(agentInstanceService.terminate(instanceId, "Manually terminated by user")).thenReturn(entity);

		// when / then
		mockMvc.perform(post("/agent-instances/{id}/terminate", instanceId))
		       .andExpect(status().isOk())
		       .andExpect(jsonPath("$.id").value(instanceId.toString()));
	}

	@Test
	void shouldReturn404WhenTerminatingNonExistentInstance() throws Exception
	{
		// given
		final UUID instanceId = UUID.randomUUID();

		when(agentInstanceService.terminate(instanceId, "Manually terminated by user"))
				.thenThrow(new AgentInstanceNotFoundException(instanceId));

		// when / then
		mockMvc.perform(post("/agent-instances/{id}/terminate", instanceId))
		       .andExpect(status().isNotFound());
	}
}
