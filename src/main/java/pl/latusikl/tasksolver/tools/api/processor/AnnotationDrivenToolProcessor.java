package pl.latusikl.tasksolver.tools.api.processor;


import org.springframework.aop.framework.ProxyFactory;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.GenericTypeResolver;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.stereotype.Component;

import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionDefinition;
import pl.latusikl.tasksolver.tools.api.ToolRegistry;
import pl.latusikl.tasksolver.tools.api.definition.AnnotationDrivenTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionTool;
import pl.latusikl.tasksolver.tools.api.definition.FunctionToolDefinition;
import pl.latusikl.tasksolver.tools.api.exception.InvalidToolException;


@Slf4j
@Component
class AnnotationDrivenToolProcessor implements BeanPostProcessor
{
	private final ToolDefinitionResolver toolDefinitionResolver;
	private final Validator validator;
	private final ToolRegistry toolRegistry;

	AnnotationDrivenToolProcessor(final ToolDefinitionResolver toolDefinitionResolver,
	                              final Validator validator,
	                              final ToolRegistry toolRegistry)
	{
		this.toolDefinitionResolver = toolDefinitionResolver;
		this.validator = validator;
		this.toolRegistry = toolRegistry;
	}

	@Override
	public Object postProcessAfterInitialization(final Object bean, final String beanName) throws BeansException
	{
		final Class<?> targetClass = AopUtils.getTargetClass(bean);
		final FunctionTool annotation = AnnotationUtils.findAnnotation(targetClass, FunctionTool.class);

		if (annotation != null)
		{
			if (!(bean instanceof final AnnotationDrivenTool<?> annotationDrivenTool))
			{
				throw new InvalidToolException("Bean '%s' is annotated with @FunctionTool but does not implement AnnotationDrivenTool".formatted(beanName));
			}

			checkAnnotationParamClassMatchAnnotationGeneric(targetClass, annotation, beanName);

			final var beanProxy = proxyToolLogic(annotationDrivenTool, targetClass, annotation);
			toolRegistry.register((AnnotationDrivenTool<?>) beanProxy);
			log.info("Registering proxied annotation-driven tool: {} ", annotation.name());
			return beanProxy;
		}

		return bean;
	}

	private void checkAnnotationParamClassMatchAnnotationGeneric(final Class<?> targetClass, final FunctionTool annotation, final String beanName)
	{
		final Class<?> resolvedType = GenericTypeResolver.resolveTypeArgument(targetClass, AnnotationDrivenTool.class);
		final Class<?> declaredParamsClass = annotation.paramsClass();

		if (resolvedType == null)
		{
			throw new InvalidToolException("Could not resolve type argument for AnnotationDrivenTool on bean %s".formatted(beanName));
		}

		if (!resolvedType.equals(declaredParamsClass))
		{
			throw new InvalidToolException("@FunctionTool paramsClass '%s' does not match AnnotationDrivenTool type argument '%s' on bean '%s'"
					.formatted(declaredParamsClass.getSimpleName(), resolvedType.getSimpleName(), beanName));
		}
	}

	private Object proxyToolLogic(final AnnotationDrivenTool<?> bean, final Class<?> targetClass, final FunctionTool annotation)
	{
		final ProxyFactory factory = new ProxyFactory(bean);
		factory.setProxyTargetClass(true);

		if (isInterfaceMethodNotOverridden(FunctionToolDefinition.TOOL_NAME_METHOD, targetClass))
		{
			factory.addAdvisor(new MethodStaticResponseAdvisor(FunctionToolDefinition.TOOL_NAME_METHOD, annotation.name()));
		}
		if (isInterfaceMethodNotOverridden(FunctionToolDefinition.TOOL_DEF_METHOD, targetClass))
		{
			final FunctionDefinition def = toolDefinitionResolver.resolve(annotation.name(), annotation.description(), annotation.paramsClass());
			factory.addAdvisor(new MethodStaticResponseAdvisor(FunctionToolDefinition.TOOL_DEF_METHOD, def));
		}
		if (isInterfaceMethodNotOverridden(FunctionToolDefinition.TOOL_PARAM_SUMMARY_METHOD, targetClass))
		{
			factory.addAdvisor(new MethodStaticResponseAdvisor(FunctionToolDefinition.TOOL_PARAM_SUMMARY_METHOD, annotation.summary()));
		}

		factory.addAdvisor(new ToolRunErrorHandlingAdvisor());

		if (annotation.paramsClass() != Void.class && annotation.validated())
		{
			factory.addAdvisor(new ToolRunParamValidationAdvisor(annotation.paramsClass(), validator));
		}

		return factory.getProxy();
	}

	private boolean isInterfaceMethodNotOverridden(final String toolNameMethod, final Class<?> targetClass)
	{
		try
		{
			return targetClass.getMethod(toolNameMethod).getDeclaringClass() == FunctionToolDefinition.class;
		}
		catch (final NoSuchMethodException e)
		{
			throw new IllegalStateException("AnnotationDrivenTool doesn't define method '%s'".formatted(toolNameMethod), e);
		}

	}

}
