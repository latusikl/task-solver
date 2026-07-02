package pl.latusikl.tasksolver.scripting;

import java.io.IOException;

import org.graalvm.polyglot.Engine;
import org.graalvm.polyglot.SandboxPolicy;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class ScriptEngine
{
	private static final String JS_LANG = "js";
	private static final String FALSE_VALUE = "false";

	private final SanitizingLogOutputStream engineOutputStream = new SanitizingLogOutputStream("[Script Engine Out]");
	private final SanitizingLogOutputStream engineOutputErrorStream = new SanitizingLogOutputStream("[Script Engine Err]");
	@Getter
	private Engine engine;

	@PostConstruct
	void postConstruct()
	{
		engine = Engine.newBuilder(JS_LANG)
		               .allowExperimentalOptions(false)
		               .sandbox(SandboxPolicy.CONSTRAINED)
		               .out(engineOutputStream)
		               .err(engineOutputErrorStream)
		               .option("js.allow-eval", FALSE_VALUE) //Disable eval() function in JavaScript
		               .option("js.unhandled-rejections", "throw") //Throw on unhandled promise rejections
		               .build();
	}

	@PreDestroy
	void preDestroy()
	{
		engine.close(true);
		try
		{
			engineOutputStream.close();
			engineOutputErrorStream.close();
		}
		catch (final IOException e)
		{
			log.error("Error closing engine output stream", e);
		}
	}
}



