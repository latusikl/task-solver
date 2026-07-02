package pl.latusikl.tasksolver.tools.api.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionDefinition;
import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionParams;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.exception.InvalidToolException;
import tools.jackson.databind.node.ObjectNode;

class FunctionToolDefinitionResolverTest
{
	private static final String TOOL_NAME = "test_tool";
	private static final String TOOL_DESC = "A test tool";

	private ToolDefinitionResolver resolver;

	@BeforeEach
	void setUp()
	{
		resolver = new ToolDefinitionResolver();
	}

	@Test
	void shouldReturnEmptyParams_whenVoidClassProvided()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, Void.class);

		assertNotNull(result);
		assertEquals(TOOL_NAME, result.name());
		assertEquals(TOOL_DESC, result.description());
		assertNotNull(result.parameters());
		assertTrue(result.parameters().properties().isEmpty());
		assertTrue(result.parameters().required().isEmpty());
	}

	@Test
	void shouldReturnEmptyParams_whenNoAnnotatedFieldsPresent()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, NoAnnotationDto.class);

		assertNotNull(result.parameters());
		assertTrue(result.parameters().properties().isEmpty());
		assertTrue(result.parameters().required().isEmpty());
	}

	@Test
	void shouldMapStringField_toStringType()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, StringFieldDto.class);

		final FunctionParams params = result.parameters();
		assertEquals(1, params.properties().size());
		assertEquals("string", params.properties().get("value").type());
		assertEquals("A string value", params.properties().get("value").description());
	}

	@Test
	void shouldMapIntegerField_toIntegerType()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, IntegerFieldDto.class);

		assertEquals("integer", result.parameters().properties().get("count").type());
	}

	@Test
	void shouldMapPrimitiveIntField_toIntegerType()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, PrimitiveIntFieldDto.class);

		assertEquals("integer", result.parameters().properties().get("count").type());
	}

	@Test
	void shouldMapBooleanField_toBooleanType()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, BooleanFieldDto.class);

		assertEquals("boolean", result.parameters().properties().get("flag").type());
	}

	@Test
	void shouldMapPrimitiveBooleanField_toBooleanType()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, PrimitiveBooleanFieldDto.class);

		assertEquals("boolean", result.parameters().properties().get("flag").type());
	}

	@Test
	void shouldMapObjectNodeField_toObjectType()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, ObjectNodeFieldDto.class);

		assertEquals("object", result.parameters().properties().get("data").type());
	}

	@Test
	void shouldMapCustomDtoField_toObjectType()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, NestedDtoFieldDto.class);

		assertEquals("object", result.parameters().properties().get("nested").type());
	}

	@Test
	void shouldUseAnnotationName_whenNameAttributeIsProvided()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, CustomNameDto.class);

		assertEquals("string", result.parameters().properties().get("custom_name").type());
		assertEquals("Custom named field", result.parameters().properties().get("custom_name").description());
	}

	@Test
	void shouldUseFieldName_whenAnnotationNameIsBlank()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, StringFieldDto.class);

		assertTrue(result.parameters().properties().containsKey("value"));
	}

	@Test
	void shouldAddToRequiredList_whenRequiredIsTrue()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, RequiredFieldDto.class);

		assertTrue(result.parameters().required().contains("mandatoryField"));
	}

	@Test
	void shouldNotAddToRequiredList_whenRequiredIsFalse()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, StringFieldDto.class);

		assertTrue(result.parameters().required().isEmpty());
	}

	@Test
	void shouldIgnorePrivateAnnotatedField()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, PrivateAnnotatedFieldDto.class);

		assertTrue(result.parameters().properties().isEmpty());
	}

	@Test
	void shouldIncludeAllAnnotatedFields_whenMultipleFieldsPresent()
	{
		final FunctionDefinition result = resolver.resolve(TOOL_NAME, TOOL_DESC, MultiFieldDto.class);

		assertEquals(3, result.parameters().properties().size());
		assertTrue(result.parameters().properties().containsKey("text"));
		assertTrue(result.parameters().properties().containsKey("number"));
		assertTrue(result.parameters().properties().containsKey("data"));
	}

	@Test
	void shouldPopulateNameAndDescription_fromArguments()
	{
		final FunctionDefinition result = resolver.resolve("my_tool", "my description", Void.class);

		assertEquals("my_tool", result.name());
		assertEquals("my description", result.description());
	}

	@Test
	void shouldThrowInvalidParameterDefinition_whenDuplicateNamesDetected()
	{
		assertThrows(InvalidToolException.class,
				() -> resolver.resolve(TOOL_NAME, TOOL_DESC, DuplicateNameDto.class));
	}

	@Test
	void shouldThrowNullPointerException_whenNameIsNull()
	{
		assertThrows(NullPointerException.class,
				() -> resolver.resolve(null, TOOL_DESC, Void.class));
	}

	@Test
	void shouldThrowNullPointerException_whenDescriptionIsNull()
	{
		assertThrows(NullPointerException.class,
				() -> resolver.resolve(TOOL_NAME, null, Void.class));
	}

	@Test
	void shouldThrowNullPointerException_whenParamObjectClassIsNull()
	{
		assertThrows(NullPointerException.class,
				() -> resolver.resolve(TOOL_NAME, TOOL_DESC, null));
	}

	// --- Test fixtures ---

	static class NoAnnotationDto
	{
		public String ignored;
	}

	static class StringFieldDto
	{
		@ToolParam(description = "A string value", required = false)
		public String value;
	}

	static class IntegerFieldDto
	{
		@ToolParam(description = "A count", required = false)
		public Integer count;
	}

	static class PrimitiveIntFieldDto
	{
		@ToolParam(description = "A count", required = false)
		public int count;
	}

	static class BooleanFieldDto
	{
		@ToolParam(description = "A flag", required = false)
		public Boolean flag;
	}

	static class PrimitiveBooleanFieldDto
	{
		@ToolParam(description = "A flag", required = false)
		public boolean flag;
	}

	static class ObjectNodeFieldDto
	{
		@ToolParam(description = "JSON data", required = false)
		public ObjectNode data;
	}

	static class NestedDtoFieldDto
	{
		@ToolParam(description = "Nested object", required = false)
		public StringFieldDto nested;
	}

	static class CustomNameDto
	{
		@ToolParam(name = "custom_name", description = "Custom named field", required = false)
		public String fieldName;
	}

	static class RequiredFieldDto
	{
		@ToolParam(description = "This is required")
		public String mandatoryField;
	}

	static class PrivateAnnotatedFieldDto
	{
		@ToolParam(description = "Should be ignored", required = false)
		private String hidden;
	}

	static class MultiFieldDto
	{
		@ToolParam(description = "Some text", required = false)
		public String text;

		@ToolParam(description = "A number", required = false)
		public Integer number;

		@ToolParam(description = "Some data", required = false)
		public ObjectNode data;
	}

	static class DuplicateNameDto
	{
		@ToolParam(name = "same", description = "First field", required = false)
		public String field1;

		@ToolParam(name = "same", description = "Second field with same name", required = false)
		public String field2;
	}
}
