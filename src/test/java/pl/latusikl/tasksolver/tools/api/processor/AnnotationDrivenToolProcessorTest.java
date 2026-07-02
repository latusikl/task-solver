package pl.latusikl.tasksolver.tools.api.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import pl.latusikl.tasksolver.agent.model.AgentLoopState;
import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionDefinition;
import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionParams;
import pl.latusikl.tasksolver.tools.api.ToolRegistry;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.exception.InvalidToolException;
import pl.latusikl.tasksolver.tools.api.exception.ToolParamsValidationException;
import pl.latusikl.tasksolver.tools.api.model.ToolCallContext;
import pl.latusikl.tasksolver.tools.api.model.ToolCallResponse;
import pl.latusikl.tasksolver.tools.api.model.ToolResponse;

class AnnotationDrivenToolProcessorTest
{
	private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
	private AnnotationDrivenToolProcessor manager;

	@SuppressWarnings("unchecked")
	private static <T> AnnotationDrivenTool<T> asAnnotationDrivenTool(final Object proxy)
	{
		return (AnnotationDrivenTool<T>) proxy;
	}

	// --- Proxy creation & pass-through ---

	private static ToolCallResponse okResponse(final String message)
	{
		return new ToolCallResponse(ToolResponse.ok(message), null, AgentLoopState.TOOL_CONTINUE);
	}

	private static ToolCallResponse okResponse()
	{
		return new ToolCallResponse(ToolResponse.ok(""), null, AgentLoopState.TOOL_CONTINUE);
	}

	// --- toolName() interception ---

	@BeforeEach
	void setUp()
	{
		manager = new AnnotationDrivenToolProcessor(new ToolDefinitionResolver(), validator, new ToolRegistry());
	}

	@Test
	void shouldReturnProxy_whenBeanHasFunctionToolAnnotation()
	{
		final var original = new SimpleVoidTool();

		final Object result = manager.postProcessAfterInitialization(original, "simpleVoidTool");

		assertNotNull(result);
		assertNotSame(original, result);
		assertInstanceOf(AnnotationDrivenTool.class, result);
		assertTrue(AopUtils.isCglibProxy(result));
	}

	// --- definition() interception ---

	@Test
	void shouldReturnOriginalBean_whenBeanIsNotAnnotated()
	{
		final var original = new UnannotatedBean();

		final Object result = manager.postProcessAfterInitialization(original, "unannotatedBean");

		assertSame(original, result);
	}

	@Test
	void shouldReturnAnnotationName_whenToolNameNotOverridden()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new SimpleVoidTool(), "simpleVoidTool"));

		assertEquals("simple-tool", proxy.toolName());
	}

	@Test
	void shouldReturnCustomName_whenToolNameIsOverridden()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new OverriddenNameTool(), "overriddenNameTool"));

		assertEquals("custom-name", proxy.toolName());
	}

	@Test
	void shouldReturnResolvedDefinition_whenDefinitionNotOverridden()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new SimpleVoidTool(), "simpleVoidTool"));

		final FunctionDefinition def = proxy.definition();

		assertNotNull(def);
		assertEquals("simple-tool", def.name());
		assertEquals("A simple tool", def.description());
		assertNotNull(def.parameters());
	}

	// --- Parameter validation ---

	@Test
	void shouldReturnCustomDefinition_whenDefinitionIsOverridden()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new OverriddenDefinitionTool(), "overriddenDefTool"));

		final FunctionDefinition def = proxy.definition();

		assertEquals("custom-definition", def.name());
	}

	@Test
	void shouldResolveParamsInDefinition_whenParamsClassHasAnnotatedFields()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new ParamTool(), "paramTool"));

		final FunctionDefinition def = proxy.definition();

		assertNotNull(def.parameters());
		assertTrue(def.parameters().properties().containsKey("query"));
		assertTrue(def.parameters().required().contains("query"));
	}

	@Test
	void shouldReturnEmptyParams_whenParamsClassIsVoid()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new SimpleVoidTool(), "simpleVoidTool"));

		final FunctionDefinition def = proxy.definition();

		assertNotNull(def.parameters());
		assertTrue(def.parameters().properties().isEmpty());
	}

	@Test
	void shouldExecuteRunSuccessfully_whenValidParamsPassed()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new ParamTool(), "paramTool"));
		final var params = new ParamTool.Params();
		params.query = "hello";

		final ToolCallResponse response = proxy.run(params, null);

		assertTrue(response.response().success());
		assertEquals("Received: hello", response.response().message());
	}

	@Test
	void shouldReturnErrorResponse_whenBeanValidationFails()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new ParamTool(), "paramTool"));
		final var params = new ParamTool.Params();
		params.query = "";

		final ToolCallResponse response = proxy.run(params, null);

		assertFalse(response.response().success());
		assertNotNull(response.response().error());
		assertTrue(response.response().error().contains("query"));
	}

	// --- Error handling ---

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Test
	void shouldReturnErrorResponse_whenWrongParamTypePassed()
	{
		final var proxy = (AnnotationDrivenTool) manager.postProcessAfterInitialization(new ParamTool(), "paramTool");

		final ToolCallResponse response = proxy.run("wrong-type-string", null);

		assertFalse(response.response().success());
		assertNotNull(response.response().error());
		assertTrue(response.response().error().contains("Params"));
		assertTrue(response.response().error().contains("String"));
	}

	@Test
	void shouldSkipValidation_whenValidatedIsFalse()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new UnvalidatedParamTool(), "unvalidatedTool"));
		final var params = new UnvalidatedParamTool.Params();
		params.name = "";

		final ToolCallResponse response = proxy.run(params, null);

		assertTrue(response.response().success());
	}

	@Test
	void shouldSkipValidation_whenParamsClassIsVoid()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new SimpleVoidTool(), "simpleVoidTool"));

		final ToolCallResponse response = proxy.run(null, null);

		assertTrue(response.response().success());
		assertEquals("void-tool-called", response.response().message());
	}

	// --- Initialization errors ---

	@Test
	void shouldReturnErrorResponse_whenToolRunThrowsToolParamsValidationException()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new ValidationExceptionThrowingTool(), "valErrorTool"));

		final ToolCallResponse response = proxy.run(null, null);

		assertFalse(response.response().success());
		assertEquals("Validation failed in tool", response.response().error());
	}

	@Test
	void shouldReturnErrorResponse_whenToolRunThrowsRuntimeException()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new ExceptionThrowingTool(), "explodingTool"));

		final ToolCallResponse response = proxy.run(null, null);

		assertFalse(response.response().success());
		assertNotNull(response.response().error());
		assertTrue(response.response().error().startsWith("Tool execution error:"));
	}

	// --- Helper ---

	@Test
	void shouldExecuteSuccessfully_whenNoExceptionThrown()
	{
		final var proxy = asAnnotationDrivenTool(
				manager.postProcessAfterInitialization(new SimpleVoidTool(), "simpleVoidTool"));

		final ToolCallResponse response = proxy.run(null, null);

		assertTrue(response.response().success());
	}

	@Test
	void shouldThrow_whenAnnotatedBeanDoesNotImplementAnnotationDrivenTool()
	{
		assertThrows(InvalidToolException.class,
				() -> manager.postProcessAfterInitialization(new AnnotatedNonImplementor(), "annotatedNonImpl"));
	}

	@Test
	void shouldThrow_whenParamsClassDoesNotMatchGenericType()
	{
		assertThrows(InvalidToolException.class,
				() -> manager.postProcessAfterInitialization(new MismatchedTypeTool(), "mismatchedTool"));
	}

	// --- Test fixtures ---

	@FunctionTool(name = "simple-tool", summary = "test", description = "A simple tool")
	static class SimpleVoidTool implements AnnotationDrivenTool<Void>
	{
		@Override
		public ToolCallResponse run(final Void params, final ToolCallContext ctx)
		{
			return okResponse("void-tool-called");
		}
	}

	@FunctionTool(name = "param-tool", summary = "test", description = "Has params", paramsClass = ParamTool.Params.class)
	static class ParamTool implements AnnotationDrivenTool<ParamTool.Params>
	{
		@Override
		public ToolCallResponse run(final Params params, final ToolCallContext ctx)
		{
			return okResponse("Received: " + params.query);
		}

		public static class Params
		{
			@ToolParam(description = "The search query")
			@NotBlank
			public String query;
		}
	}

	@FunctionTool(name = "unvalidated-tool", summary = "test", description = "No validation", paramsClass = UnvalidatedParamTool.Params.class, validated = false)
	static class UnvalidatedParamTool implements AnnotationDrivenTool<UnvalidatedParamTool.Params>
	{
		@Override
		public ToolCallResponse run(final Params params, final ToolCallContext ctx)
		{
			return okResponse("unvalidated-called");
		}

		public static class Params
		{
			@NotBlank
			public String name;
		}
	}

	@FunctionTool(name = "annotation-name", summary = "test", description = "Has overridden name")
	static class OverriddenNameTool implements AnnotationDrivenTool<Void>
	{
		@Override
		public String toolName()
		{
			return "custom-name";
		}

		@Override
		public ToolCallResponse run(final Void params, final ToolCallContext ctx)
		{
			return okResponse();
		}
	}

	@FunctionTool(name = "annotation-def-name", summary = "test", description = "Has overridden definition")
	static class OverriddenDefinitionTool implements AnnotationDrivenTool<Void>
	{
		@Override
		public FunctionDefinition definition()
		{
			return FunctionDefinition.builder()
			                         .name("custom-definition")
			                         .description("Custom description")
			                         .parameters(FunctionParams.builder()
			                                                   .type("object")
			                                                   .properties(Map.of())
			                                                   .build())
			                         .build();
		}

		@Override
		public ToolCallResponse run(final Void params, final ToolCallContext ctx)
		{
			return okResponse();
		}
	}

	static class UnannotatedBean
	{
	}

	@FunctionTool(name = "non-tool", summary = "test", description = "Not an AnnotationDrivenTool")
	static class AnnotatedNonImplementor
	{
	}

	@FunctionTool(name = "mismatched-tool", summary = "test", description = "Mismatched type")
	static class MismatchedTypeTool implements AnnotationDrivenTool<ParamTool.Params>
	{
		@Override
		public ToolCallResponse run(final ParamTool.Params params, final ToolCallContext ctx)
		{
			return okResponse();
		}
	}

	@FunctionTool(name = "exploding-tool", summary = "test", description = "Throws RuntimeException")
	static class ExceptionThrowingTool implements AnnotationDrivenTool<Void>
	{
		@Override
		public ToolCallResponse run(final Void params, final ToolCallContext ctx)
		{
			throw new RuntimeException("Something went wrong");
		}
	}

	@FunctionTool(name = "val-error-tool", summary = "test", description = "Throws ToolParamsValidationException")
	static class ValidationExceptionThrowingTool implements AnnotationDrivenTool<Void>
	{
		@Override
		public ToolCallResponse run(final Void params, final ToolCallContext ctx)
		{
			throw new ToolParamsValidationException("Validation failed in tool");
		}
	}
}
