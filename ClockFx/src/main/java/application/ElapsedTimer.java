package application;

import java.time.Duration;
import java.util.function.LongSupplier;

/** Stopwatch based on a monotonic clock (System.nanoTime), immune to wall-clock changes. */
public class ElapsedTimer {

	private final LongSupplier nanoClock;
	private Duration accumulated = Duration.ZERO;
	private long startedAt;
	private boolean running;

	public ElapsedTimer() {
		this(System::nanoTime);
	}

	public ElapsedTimer(LongSupplier nanoClock) {
		this.nanoClock = nanoClock;
	}

	public void start() {
		if (!running) {
			startedAt = nanoClock.getAsLong();
			running = true;
		}
	}

	public void stop() {
		if (running) {
			accumulated = elapsed();
			running = false;
		}
	}

	public boolean isRunning() {
		return running;
	}

	public Duration elapsed() {
		if (!running) {
			return accumulated;
		}
		return accumulated.plusNanos(nanoClock.getAsLong() - startedAt);
	}

	/** Replaces the elapsed time, keeping the running state. */
	public void set(Duration d) {
		accumulated = d.isNegative() ? Duration.ZERO : d;
		if (running) {
			startedAt = nanoClock.getAsLong();
		}
	}

	public void reset() {
		set(Duration.ZERO);
	}
}
