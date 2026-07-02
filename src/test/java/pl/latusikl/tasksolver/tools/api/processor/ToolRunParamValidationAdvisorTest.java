package pl.latusikl.tasksolver.tools.api.processor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Method;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.MethodBeforeAdvice;
import org.springframework.aop.support.NameMatchMethodPointcut;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.NotBlank;
import pl.latusikl.tasksolver.tools.api.exception.ToolParamsValidationException;

class ToolRunParamValidationAdvisorTest
{
	private static ValidatorFactory validatorFactory;
	private static Validator validator;

	private ToolRunParamValidationAdvisor advisor;
	private MethodBeforeAdvice advice;

	@BeforeAll
	static void setUpValidator()
	{
		validatorFactory = Validation.buildDefaultValidatorFactory();
		validator = validatorFactory.getValidator();
	}

	@AfterAll
	static void closeValidatorFactory()
	{
		validatorFactory.close();
	}

	@BeforeEach
	void setUp()
	{
		advisor = new ToolRunParamValidationAdvisor(ValidatedParams.class, validator);
		advice = (MethodBeforeAdvice) advisor.getAdvice();
	}

	@Test
	void shouldProceedWithoutExceptionWhenParamsAreValid()
	{
		// given
		final ValidatedParams params = new ValidatedParams("hello");
		final Object[] args = { params, new Object() };

		// when / then
		assertDoesNotThrow(() -> advice.before(null, args, null));
	}

	@Test
	void shouldThrowExceptionWhenParamCountIsWrong()
	{
		// given
		final Object[] args = { new ValidatedParams("hello") }; // only 1 arg instead of 2

		// when / then
		assertThrows(ToolParamsValidationException.class, () -> advice.before(null, args, null));
	}

	@Test
	void shouldThrowToolParamsValidationExceptionWhenConstraintViolated()
	{
		// given
		final ValidatedParams invalidParams = new ValidatedParams(""); // @NotBlank violation
		final Object[] args = { invalidParams, new Object() };

		// when
		final ToolParamsValidationException ex = assertThrows(
				ToolParamsValidationException.class,
				() -> advice.before(null, args, null));

		// then
		assertThat(ex.getMessage()).contains("value");
	}

	@Test
	void shouldTargetRunMethodWithPointcut() throws Exception
	{
		// given
		final NameMatchMethodPointcut pointcut = (NameMatchMethodPointcut) advisor.getPointcut();
		final Method runMethod = ValidatedParams.class.getDeclaredMethod("run");

		// when / then
		assertThat(pointcut.matches(runMethod, ValidatedParams.class)).isTrue();
	}

	static class ValidatedParams
	{
		@NotBlank
		public String value;

		ValidatedParams(final String value)
		{
			this.value = value;
		}

		public void run()
		{
		}
	}
}
