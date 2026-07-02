package pl.latusikl.tasksolver.tools.api.processor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Method;

import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.NameMatchMethodPointcut;

class MethodStaticResponseAdvisorTest
{
	private static final String METHOD_NAME = "targetMethod";
	private static final String STATIC_RESPONSE = "static-value";

	private MethodStaticResponseAdvisor advisor;
	private MethodInterceptor interceptor;

	@BeforeEach
	void setUp()
	{
		advisor = new MethodStaticResponseAdvisor(METHOD_NAME, STATIC_RESPONSE);
		interceptor = (MethodInterceptor) advisor.getAdvice();
	}

	@Test
	void shouldReturnStaticResponseWhenMethodNameMatches() throws Throwable
	{
		// given
		final MethodInvocation invocation = mock(MethodInvocation.class);

		// when
		final Object result = interceptor.invoke(invocation);

		// then
		assertThat(result).isEqualTo(STATIC_RESPONSE);
		verify(invocation, never()).proceed();
	}

	@Test
	void shouldProceedToActualMethodWhenMethodNameDoesNotMatch() throws Exception
	{
		// given
		final NameMatchMethodPointcut pointcut = (NameMatchMethodPointcut) advisor.getPointcut();
		final Method otherMethod = Object.class.getMethod("toString");

		// when
		final boolean matches = pointcut.matches(otherMethod, Object.class);

		// then
		assertThat(matches).isFalse();
	}
}
