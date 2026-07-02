package pl.latusikl.tasksolver.tools.api.processor;

import static org.springframework.beans.factory.config.BeanDefinition.ROLE_INFRASTRUCTURE;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.context.annotation.Role;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionDefinition;
import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionParamDesc;
import pl.latusikl.tasksolver.aiclient.dto.completions.FunctionParams;
import pl.latusikl.tasksolver.tools.api.definition.ToolParam;
import pl.latusikl.tasksolver.tools.api.exception.InvalidToolException;

@Slf4j
@Component
@Role(ROLE_INFRASTRUCTURE)
class ToolDefinitionResolver
{
	public static final String PARAM_TYPE_OBJECT = "object";
	public static final String PARAM_TYPE_STRING = "string";
	public static final String PARAM_TYPE_INTEGER = "integer";
	public static final String PARAM_TYPE_BOOLEAN = "boolean";

	public FunctionDefinition resolve(final String name, final String description, final Class<?> paramObjectClass)
	{
		Objects.requireNonNull(name, "name must not be null");
		Objects.requireNonNull(description, "description must not be null");
		Objects.requireNonNull(paramObjectClass, "paramObjectClass must not be null");

		if (Void.class == paramObjectClass)
		{
			return buildDefinition(name, description, toFunctionParams(Collections.emptySet()));
		}

		final Set<ParamDefinition> params = new LinkedHashSet<>();
		final Set<String> seenNames = new LinkedHashSet<>();
		for (final Field field : paramObjectClass.getFields())
		{
			if (!field.isAnnotationPresent(ToolParam.class))
			{
				log.info("Skipping the parameter class '{}' field '{}' - not @ToolParam annotation present.", paramObjectClass.getSimpleName(), field.getName());
				continue;
			}
			final ToolParam annotation = field.getAnnotation(ToolParam.class);
			final String paramName = annotation.name().isBlank() ? field.getName() : annotation.name();
			if (!seenNames.add(paramName))
			{
				throw new InvalidToolException("Duplicate parameter name '%s' in class '%s'".formatted(paramName, paramObjectClass.getSimpleName()));
			}
			final String type = resolveType(field.getType());
			params.add(new ParamDefinition(paramName, type, annotation.description(), annotation.required()));
		}

		return buildDefinition(name, description, toFunctionParams(params));
	}

	private FunctionDefinition buildDefinition(final String name, final String description, final FunctionParams params)
	{
		return FunctionDefinition.builder()
		                         .name(name)
		                         .description(description)
		                         .parameters(params)
		                         .build();
	}

	private String resolveType(final Class<?> fieldType)
	{
		if (fieldType == String.class)
		{
			return PARAM_TYPE_STRING;
		}
		if (fieldType == Integer.class || fieldType == int.class)
		{
			return PARAM_TYPE_INTEGER;
		}
		if (fieldType == Boolean.class || fieldType == boolean.class)
		{
			return PARAM_TYPE_BOOLEAN;
		}
		return PARAM_TYPE_OBJECT;
	}

	private FunctionParams toFunctionParams(final Set<ParamDefinition> params)
	{
		final List<String> required;
		final Map<String, FunctionParamDesc> props;
		if (params.isEmpty())
		{
			required = Collections.emptyList();
			props = Collections.emptyMap();
		}
		else
		{
			props = mapToFunctionProps(params);
			required = getRequiredParams(params);
		}
		return FunctionParams.builder()
		                     .type(PARAM_TYPE_OBJECT)
		                     .properties(props)
		                     .required(required)
		                     .build();
	}

	private Map<String, FunctionParamDesc> mapToFunctionProps(final Set<ParamDefinition> params)
	{
		return params.stream()
		             .map(p -> Map.entry(p.name(), FunctionParamDesc.builder()
		                                                            .type(p.type())
		                                                            .description(p.description())
		                                                            .build()))
		             .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
	}

	private List<String> getRequiredParams(final Set<ParamDefinition> params)
	{
		return params.stream()
		             .filter(ParamDefinition::required)
		             .map(ParamDefinition::name)
		             .toList();
	}

	private record ParamDefinition(String name, String type, String description, boolean required)
	{
	}
}
