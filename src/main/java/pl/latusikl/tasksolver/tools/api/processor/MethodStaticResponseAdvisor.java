package pl.latusikl.tasksolver.tools.api.processor;

import org.aopalliance.aop.Advice;
import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.aop.Pointcut;
import org.springframework.aop.PointcutAdvisor;
import org.springframework.aop.support.NameMatchMethodPointcut;

class MethodStaticResponseAdvisor implements PointcutAdvisor
{

	private final Object methodResponse;
	private final String methodName;

	MethodStaticResponseAdvisor(final String methodName, final Object methodResponse)
	{
		this.methodResponse = methodResponse;
		this.methodName = methodName;
	}

	@Override
	public Pointcut getPointcut()
	{
		final var namePointcut = new NameMatchMethodPointcut();
		namePointcut.setMappedName(methodName);
		return namePointcut;
	}

	@Override
	public Advice getAdvice()
	{
		return (MethodInterceptor) _ -> methodResponse;
	}
}
