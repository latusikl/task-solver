package pl.latusikl.tasksolver.common.service;

import java.util.List;

import org.springframework.stereotype.Component;

import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.EncodingRegistry;
import com.knuddels.jtokkit.api.ModelType;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class TokenCounter
{
	private EncodingRegistry registry;

	@PostConstruct
	public void loadEncodings()
	{
		registry = Encodings.newDefaultEncodingRegistry();
	}

	public int countTokens(final String input)
	{
		return registry.getEncodingForModel(ModelType.GPT_4O).countTokens(input);
	}

	public int countTokens(final List<String> inputs)
	{
		return inputs.stream()
		             .map(this::countTokens)
		             .mapToInt(Integer::intValue)
		             .sum();
	}
}
