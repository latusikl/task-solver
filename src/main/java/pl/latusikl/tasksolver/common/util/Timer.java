package pl.latusikl.tasksolver.common.util;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class Timer
{
	private Timer()
	{
		this.startTime = System.nanoTime();
	}

	private final long startTime;
	private long endTime = -1;

	public static Timer start()
	{
		return new Timer();
	}

	public void stop()
	{
		this.endTime = System.nanoTime();
	}

	public long elapsedTimeInMillis()
	{
		stopAndWarnIfRequired();
		return (endTime - startTime) / 1_000_000;
	}

	private void stopAndWarnIfRequired()
	{
		if (endTime == -1)
		{
			log.warn("Timer has not been stopped before getting stats!");
			stop();
		}
	}

	public long elapsedTimeInSeconds()
	{
		stopAndWarnIfRequired();
		return (endTime - startTime) / 1_000_000_000;
	}

	public String formattedElapsedTime()
	{
		stopAndWarnIfRequired();
		final long totalMillis = elapsedTimeInMillis();
		final long millisPart = totalMillis % 1000;
		final long seconds = (totalMillis / 1000) % 60;
		final long minutes = (totalMillis / (1000 * 60)) % 60;
		return String.format("%02d:%02d.%03d", minutes, seconds, millisPart);
	}

}
