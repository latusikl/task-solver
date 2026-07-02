package pl.latusikl.tasksolver.agent.config;

import java.util.concurrent.Executor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
public class AgentAsyncConfig
{
	@Value("${ai.agent.executor.max-pool-size:5}")
	private int maxPoolSize;

	@Value("${ai.agent.executor.core-pool-size:5}")
	private int corePoolSize;

	@Value("${ai.agent.executor.queue-capacity:100}")
	private int queueCapacity;

	@Bean
	public Executor agentExecutorPool()
	{
		final ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(corePoolSize);
		executor.setMaxPoolSize(maxPoolSize);
		executor.setQueueCapacity(queueCapacity);
		executor.setThreadNamePrefix("agent-runner-");
		executor.initialize();
		return executor;
	}
}
