package pl.latusikl.tasksolver.tools.api.controller;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import pl.latusikl.tasksolver.agent.converter.AgentDefinitionToAgentEntityConverter;
import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionDefinition;
import pl.latusikl.tasksolver.tools.api.ToolRegistry;
import pl.latusikl.tasksolver.tools.api.definition.FunctionToolDefinition;

@WebMvcTest(value = ToolController.class, excludeFilters = @ComponentScan.Filter(
		type = FilterType.ASSIGNABLE_TYPE,
		classes = AgentDefinitionToAgentEntityConverter.class
))
class ToolControllerTest
{
	@MockitoBean
	private ToolRegistry toolRegistry;

	@Autowired
	private MockMvc mockMvc;

	@Test
	void getTool_withKnownName_returns200WithNameAndDescription() throws Exception
	{
		// given
		final String toolName = "search-tool";
		final String description = "Searches the web for the given query.";
		final FunctionDefinition funcDef = FunctionDefinition.builder()
		                                                     .name(toolName)
		                                                     .description(description)
		                                                     .build();
		@SuppressWarnings("unchecked") final FunctionToolDefinition<?> toolDef = mock(FunctionToolDefinition.class);
		when(toolDef.definition()).thenReturn(funcDef);
		when(toolDef.summary()).thenReturn(description);

		when(toolRegistry.hasToolByName(toolName)).thenReturn(true);
		doReturn(toolDef).when(toolRegistry).getFunctionTool(toolName);

		// when / then
		mockMvc.perform(get("/tools/" + toolName))
		       .andExpect(status().isOk())
		       .andExpect(jsonPath("$.name").value(toolName))
		       .andExpect(jsonPath("$.description").value(description));
	}

	@Test
	void getTool_withUnknownName_returns404() throws Exception
	{
		// given
		final String toolName = "does-not-exist";
		when(toolRegistry.hasToolByName(toolName)).thenReturn(false);

		// when / then
		mockMvc.perform(get("/tools/" + toolName))
		       .andExpect(status().isNotFound());
	}
}
