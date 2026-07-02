package pl.latusikl.tasksolver.workflow.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import pl.latusikl.tasksolver.agent.entity.AgentInstanceEntity;
import pl.latusikl.tasksolver.agent.exception.AgentNotFoundException;
import pl.latusikl.tasksolver.workflow.dto.OrchestratedSession;
import pl.latusikl.tasksolver.workflow.entity.SessionEntity;
import pl.latusikl.tasksolver.workflow.exception.SessionNotFoundException;
import pl.latusikl.tasksolver.workflow.service.SessionService;

@WebMvcTest(value = SessionController.class, excludeFilters = @ComponentScan.Filter(
		type = FilterType.ASSIGNABLE_TYPE,
		classes = AgentDefinitionToAgentEntityConverter.class
))
class SessionControllerTest
{
	@MockitoBean
	private SessionService sessionService;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void createSession_WithOrchestrator_withValidOrchestrator_returns201WithLocationAndBody() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final UUID instanceId = UUID.randomUUID();
		final String agentName = "my-agent";

		when(sessionService.createWithOrchestrator(agentName)).thenReturn(
				OrchestratedSession.builder()
				                   .session(SessionEntity.builder().id(sessionId).build())
				                   .orchestrator(AgentInstanceEntity.builder().id(instanceId).agentName(agentName).build())
				                   .build());

		// when / then
		mockMvc.perform(post("/sessions")
				       .contentType(MediaType.APPLICATION_JSON)
				       .content("{\"orchestrator_name\":\"" + agentName + "\"}"))
		       .andExpect(status().isCreated())
		       .andExpect(header().string("Location", "http://localhost/sessions/" + sessionId));
	}

	@Test
	void createSession_WithOrchestrator_withUnknownOrchestrator_returns404() throws Exception
	{
		// given
		when(sessionService.createWithOrchestrator("unknown-agent")).thenThrow(new AgentNotFoundException("unknown-agent"));

		// when / then
		mockMvc.perform(post("/sessions")
				       .contentType(MediaType.APPLICATION_JSON)
				       .content("{\"orchestrator_name\":\"unknown-agent\"}"))
		       .andExpect(status().isNotFound());
	}

	@Test
	void createSession_WithOrchestrator_withBlankOrchestratorName_returns400() throws Exception
	{
		// given — blank orchestrator name in body

		// when / then
		mockMvc.perform(post("/sessions")
				       .contentType(MediaType.APPLICATION_JSON)
				       .content("{\"orchestrator_name\":\"\"}"))
		       .andExpect(status().isBadRequest());
	}

	@Test
	void createSession_WithOrchestrator_withMissingOrchestratorName_returns400() throws Exception
	{
		// given — empty body

		// when / then
		mockMvc.perform(post("/sessions")
				       .contentType(MediaType.APPLICATION_JSON)
				       .content("{}"))
		       .andExpect(status().isBadRequest());
	}

	@Test
	void getSession_withValidId_returns200WithSessionData() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		final UUID instanceId = UUID.randomUUID();
		final String agentName = "my-agent";

		final OrchestratedSession orchestratedSession = OrchestratedSession.builder()
		                                                                   .session(SessionEntity.builder().id(sessionId).build())
		                                                                   .orchestrator(AgentInstanceEntity.builder().id(instanceId).agentName(agentName).build())
		                                                                   .build();

		when(sessionService.getSessionWithOrchestrator(sessionId)).thenReturn(orchestratedSession);

		// when / then
		mockMvc.perform(get("/sessions/" + sessionId))
		       .andExpect(status().isOk())
		       .andExpect(jsonPath("$.session_id").value(sessionId.toString()))
		       .andExpect(jsonPath("$.agent_instance_id").value(instanceId.toString()))
		       .andExpect(jsonPath("$.agent_name").value(agentName));
	}

	@Test
	void getSession_withUnknownId_returns404() throws Exception
	{
		// given
		final UUID sessionId = UUID.randomUUID();
		when(sessionService.getSessionWithOrchestrator(sessionId)).thenThrow(new SessionNotFoundException("Session not found: " + sessionId));

		// when / then
		mockMvc.perform(get("/sessions/" + sessionId))
		       .andExpect(status().isNotFound());
	}
}
