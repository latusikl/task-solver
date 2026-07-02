package pl.latusikl.tasksolver.tools.api.definition;

import pl.latusikl.tasksolver.tools.api.exception.InvalidToolDefinitionException;

public interface AnnotationDrivenTool<T> extends FunctionToolDefinition<T>
{
	@Override
	@SuppressWarnings("unchecked")
	default Class<T> paramsClass()
	{
		final var annotation = this.getClass().getAnnotation(FunctionTool.class);
		if (annotation == null)
		{
			throw new InvalidToolDefinitionException(
					"AnnotationDrivenTool implementation must be annotated with @FunctionTool");
		}
		return (Class<T>) annotation.paramsClass();
	}
}
