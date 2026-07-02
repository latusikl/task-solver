package pl.latusikl.tasksolver.common.db;

import java.lang.reflect.Type;

import org.hibernate.type.descriptor.WrapperOptions;
import org.hibernate.type.descriptor.java.JavaType;
import org.hibernate.type.format.AbstractJsonFormatMapper;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.json.JsonMapper;

///Custom JSON formatter to fix the incompatibility between the new Jackson 3 and Spring Boot Hibernate integration
///See [the blog post on LinkedIn](https://www.linkedin.com/pulse/spring-boot-4-jackson-3-hibernate-json-missing-trap-aleman-rojas-cadce/)
///Waiting for a proper fix in Spring Boot.
///See [Hibernate PR](https://github.com/hibernate/hibernate-orm/pull/11357)
public final class CustomHibernateJsonFormatter extends AbstractJsonFormatMapper
{

	private final JsonMapper jsonMapper;

	public CustomHibernateJsonFormatter()
	{
		this(JsonMapper.builder().build());
	}

	public CustomHibernateJsonFormatter(final JsonMapper jsonMapper)
	{
		this.jsonMapper = jsonMapper;
	}

	@Override
	public <T> void writeToTarget(final T value, final JavaType<T> javaType, final Object target, final WrapperOptions options)
	{
		jsonMapper.writerFor(jsonMapper.constructType(javaType.getJavaType()))
		          .writeValue((JsonGenerator) target, value);
	}

	@Override
	public <T> T readFromSource(final JavaType<T> javaType, final Object source, final WrapperOptions options)
	{
		return jsonMapper.readValue((JsonParser) source, jsonMapper.constructType(javaType.getJavaType()));
	}

	@Override
	public boolean supportsSourceType(final Class<?> sourceType)
	{
		return JsonParser.class.isAssignableFrom(sourceType);
	}

	@Override
	public boolean supportsTargetType(final Class<?> targetType)
	{
		return JsonGenerator.class.isAssignableFrom(targetType);
	}

	@Override
	public <T> T fromString(final CharSequence charSequence, final Type type)
	{
		return jsonMapper.readValue(charSequence.toString(), jsonMapper.constructType(type));
	}

	@Override
	public <T> String toString(final T value, final Type type)
	{
		return jsonMapper.writerFor(jsonMapper.constructType(type)).writeValueAsString(value);
	}
}
