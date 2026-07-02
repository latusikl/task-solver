package pl.latusikl.tasksolver.tools.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionDefinition;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionToolDefinition;

class ToolRegistryTest
{
	private ToolRegistry registry;

	@BeforeEach
	void setUp()
	{
		registry = new ToolRegistry();
	}

	@Test
	void shouldReturnTrue_whenToolIsRegistered()
	{
		registry.register(createMockTool("test-tool"));

		assertTrue(registry.hasToolByName("test-tool"));
	}

	@Test
	void shouldReturnFalse_whenToolIsNotRegistered()
	{
		assertFalse(registry.hasToolByName("non-existent-tool"));
	}

	@Test
	void shouldReturnAllToolNames_whenGettingRegisteredToolNames()
	{
		registry.register(createMockTool("tool-1"));
		registry.register(createMockTool("tool-2"));
		registry.register(createMockTool("tool-3"));

		final Set<String> result = registry.getRegisteredToolNames();

		assertEquals(3, result.size());
		assertTrue(result.contains("tool-1"));
		assertTrue(result.contains("tool-2"));
		assertTrue(result.contains("tool-3"));
	}

	@Test
	void shouldReturnEmptySet_whenNoToolsRegistered()
	{
		assertTrue(registry.getRegisteredToolNames().isEmpty());
	}

	@Test
	void shouldReturnTool_whenGettingFunctionTool()
	{
		final AnnotationDrivenTool<?> mockTool = createMockTool("test-tool");
		registry.register(mockTool);

		final FunctionToolDefinition<?> result = registry.getFunctionTool("test-tool");

		assertNotNull(result);
		assertSame(mockTool, result);
	}

	@Test
	void shouldReturnToolDefinition_whenGettingDefinition()
	{
		registry.register(createMockTool("test-tool"));

		final FunctionDefinition result = registry.getDefinition("test-tool");

		assertNotNull(result);
		assertEquals("test-tool", result.name());
	}

	@Test
	void shouldThrow_whenDuplicateToolNamesRegistered()
	{
		registry.register(createMockTool("same-name"));

		assertThrows(IllegalStateException.class,
				() -> registry.register(createMockTool("same-name")));
	}

	@Test
	void shouldReturnOnlyRequestedDefinitions_whenGettingFilteredDefinitions()
	{
		registry.register(createMockTool("tool-1"));
		registry.register(createMockTool("tool-2"));
		registry.register(createMockTool("tool-3"));

		final List<FunctionDefinition> result = registry.getDefinitions(List.of("tool-1", "tool-3"));

		assertEquals(2, result.size());
		assertEquals("tool-1", result.get(0).name());
		assertEquals("tool-3", result.get(1).name());
	}

	@Test
	void shouldIgnoreUnknownNames_whenGettingFilteredDefinitions()
	{
		registry.register(createMockTool("tool-1"));

		final List<FunctionDefinition> result = registry.getDefinitions(List.of("tool-1", "non-existent"));

		assertEquals(1, result.size());
		assertEquals("tool-1", result.get(0).name());
	}

	@Test
	void shouldReturnEmptyList_whenGettingFilteredDefinitionsWithEmptyList()
	{
		registry.register(createMockTool("tool-1"));

		final List<FunctionDefinition> result = registry.getDefinitions(List.of());

		assertTrue(result.isEmpty());
	}

	@SuppressWarnings("unchecked")
	private AnnotationDrivenTool<?> createMockTool(final String name)
	{
		final AnnotationDrivenTool<?> tool = mock(AnnotationDrivenTool.class);
		when(tool.toolName()).thenReturn(name);
		when(tool.definition()).thenReturn(
				FunctionDefinition.builder()
				                  .name(name)
				                  .description("Mock tool: " + name)
				                  .build()
		);
		return tool;
	}
}
