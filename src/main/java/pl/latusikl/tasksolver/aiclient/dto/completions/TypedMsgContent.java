package pl.latusikl.tasksolver.aiclient.dto.completions;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonValue;

import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TypedMsgContent(
		MsgType type,
		String text,
		@JsonProperty("image_url") ImageUrl imageUrl)
{

	public enum MsgType
	{
		TEXT("text"),
		IMAGE_URL("image_url");

		MsgType(final String code)
		{
			this.code = code;
		}

		private final String code;

		@JsonValue
		public String getCode()
		{
			return code;
		}
	}

	public enum ImageDetail
	{
		AUTO("auto"),
		HIGH("high"),
		LOW("low");

		ImageDetail(final String code)
		{
			this.code = code;
		}

		private final String code;

		@JsonValue
		public String getCode()
		{
			return code;
		}
	}

	@Builder
	@JsonInclude(JsonInclude.Include.NON_NULL)
	public record ImageUrl(String url, ImageDetail detail)
	{
	}

}
