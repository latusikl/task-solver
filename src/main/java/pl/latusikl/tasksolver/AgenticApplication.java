package pl.latusikl.tasksolver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@SpringBootApplication
@EnableScheduling
public class AgenticApplication
{
	static void main(final String[] args)
	{
		SpringApplication.run(AgenticApplication.class, args);
	}
}
