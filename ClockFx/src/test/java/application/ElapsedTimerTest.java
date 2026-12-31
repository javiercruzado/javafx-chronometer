package application;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class ElapsedTimerTest {

	@Test
	void accumulatesOnlyWhileRunning() {
		AtomicLong clock = new AtomicLong();
		ElapsedTimer t = new ElapsedTimer(clock::get);
		t.start();
		clock.addAndGet(2_000_000_000L);
		t.stop();
		clock.addAndGet(10_000_000_000L);
		assertEquals(Duration.ofSeconds(2), t.elapsed());
		t.start();
		clock.addAndGet(1_500_000_000L);
		assertEquals(Duration.ofMillis(3500), t.elapsed());
	}

	@Test
	void setAndResetWhileRunning() {
		AtomicLong clock = new AtomicLong();
		ElapsedTimer t = new ElapsedTimer(clock::get);
		t.start();
		clock.addAndGet(5_000_000_000L);
		t.set(Duration.ofHours(1));
		clock.addAndGet(1_000_000_000L);
		assertEquals(Duration.ofHours(1).plusSeconds(1), t.elapsed());
		t.reset();
		assertEquals(Duration.ZERO, t.elapsed());
		assertTrue(t.isRunning());
	}
}
