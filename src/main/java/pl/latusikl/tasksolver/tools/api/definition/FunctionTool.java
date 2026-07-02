package pl.latusikl.tasksolver.tools.api.definition;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.stereotype.Component;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Component
public @interface FunctionTool
{
	String name();

	String description();

	String summary();

	Class<?> paramsClass() default Void.class;

	boolean validated() default true;
}
