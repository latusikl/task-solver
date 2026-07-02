package pl.latusikl.tasksolver.tools.api.processor;

import static pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool.TOOL_RUN_METHOD;

import java.util.stream.Collectors;

import org.aopalliance.aop.Advice;
import org.springframework.aop.MethodBeforeAdvice;
import org.springframework.aop.Pointcut;
import org.springframework.aop.PointcutAdvisor;
import org.springframework.aop.support.NameMatchMethodPointcut;

import jakarta.validation.Validator;
import pl.latusikl.tasksolver.tools.api.exception.ToolParamsValidationException;

class ToolRunParamValidationAdvisor implements PointcutAdvisor
{
	private final Class<?> paramsClass;
	private final Validator validator;

	ToolRunParamValidationAdvisor(final Class<?> paramsClass, final Validator validator)
	{
		this.paramsClass = paramsClass;
		this.validator = validator;
	}

	@Override
	public Pointcut getPointcut()
	{
		final var namePointcut = new NameMatchMethodPointcut();
		namePointcut.setMappedName(TOOL_RUN_METHOD);
		return namePointcut;
	}

	@Override
	public Advice getAdvice()
	{
		return (MethodBeforeAdvice) (_, args, _) ->
		{
			if (args.length != 2)
			{
				throw new ToolParamsValidationException("Expected two parameters (<PARAMETERS_OBJ>, <TOOL_CONTEXT_OBJ>) for the tool. Check the Tool definition");
			}
			final Object params = args[0];
			if (!paramsClass.isInstance(params))
			{
				final var expectedParamsClass = paramsClass.getSimpleName();
				final var realParamClass = params != null ? params.getClass().getSimpleName() : "null";
				throw new ToolParamsValidationException(
						"Expected parameter of type '%s' but got '%s'. Check the Tool definition"
								.formatted(expectedParamsClass, realParamClass));
			}
			runBeanValidation(params);
		};
	}

	private void runBeanValidation(final Object params)
	{
		final var violations = validator.validate(params);
		if (!violations.isEmpty())
		{
			final String msg = violations.stream()
			                             .map(v -> v.getPropertyPath() + ": " + v.getMessage())
			                             .collect(Collectors.joining("\n"));
			throw new ToolParamsValidationException(msg);
		}
	}
}
