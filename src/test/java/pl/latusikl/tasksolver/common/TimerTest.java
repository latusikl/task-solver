package pl.latusikl.tasksolver.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import pl.latusikl.tasksolver.common.util.Timer;

class TimerTest
{
	private static final long FIFTY_MS_NS = 50L * 1_000_000L;

	@Test
	void elapsedTimeInMillis_returnsPositiveDelta_afterStop() throws InterruptedException
	{
		final Timer t = Timer.start();
		Thread.sleep(50);
		t.stop();

		final long ms = t.elapsedTimeInMillis();
		assertTrue(ms >= 40, "elapsed millis should be ~50, got: " + ms);
		assertTrue(ms < 5_000, "elapsed millis should be in a sane range, got: " + ms);
	}

	@Test
	void elapsedTimeInSeconds_returnsZero_forShortRun()
	{
		final Timer t = Timer.start();
		t.stop();

		assertEquals(0L, t.elapsedTimeInSeconds());
	}

	@Test
	void elapsedTimeInSeconds_returnsAtLeastOne_afterOneSecondSleep() throws InterruptedException
	{
		final Timer t = Timer.start();
		Thread.sleep(1_050);
		t.stop();

		assertTrue(t.elapsedTimeInSeconds() >= 1L);
	}

	@Test
	void elapsedTimeInMillis_autoStops_whenNotStopped()
	{
		final Timer t = Timer.start();
		assertTrue(t.elapsedTimeInMillis() >= 0L);
	}

	@Test
	void elapsedTimeInSeconds_autoStops_whenNotStopped()
	{
		final Timer t = Timer.start();
		assertTrue(t.elapsedTimeInSeconds() >= 0L);
	}

	@Test
	void formattedElapsedTime_autoStops_whenNotStopped()
	{
		final Timer t = Timer.start();
		assertTrue(t.formattedElapsedTime().matches("^\\d{2}:\\d{2}\\.\\d{3}$"));
	}

	@Test
	void formattedElapsedTime_matchesMmSsMmmFormat() throws InterruptedException
	{
		final Timer t = Timer.start();
		Thread.sleep(50);
		t.stop();

		final String formatted = t.formattedElapsedTime();
		assertTrue(formatted.matches("^\\d{2}:\\d{2}\\.\\d{3}$"), "unexpected format: " + formatted);
		assertTrue(formatted.startsWith("00:00."), "unexpected prefix: " + formatted);
	}

	@Test
	void start_returnsIndependentInstancePerCall()
	{
		final Timer a = Timer.start();
		final Timer b = Timer.start();
		assertNotSame(a, b);

		a.stop();
		b.stop();
		assertTrue(a.elapsedTimeInMillis() >= 0);
		assertTrue(b.elapsedTimeInMillis() >= 0);
	}
}
