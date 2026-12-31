package application;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import application.jaxb.WorkingLog;

class LogStatsAndCsvTest {

	@TempDir
	Path dir;

	private WorkingLog sample() {
		WorkingLog wl = new WorkingLog();
		wl.setDuration(LocalDate.of(2024, 1, 1), Duration.ofHours(8));
		wl.setDuration(LocalDate.of(2024, 1, 2), Duration.ofHours(6));
		return wl;
	}

	@Test
	void statistics() {
		LogStats s = new LogStats(sample(), LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 3), 8);
		assertEquals(2, s.daysWorked);
		assertEquals(Duration.ofHours(14), s.total);
		assertEquals(Duration.ofHours(7), s.average);
		assertEquals(LocalDate.of(2024, 1, 1), s.longestDay);
		assertEquals(Duration.ofHours(24), s.expected);
		assertEquals("-10:00:00", LogStats.format(s.balance()));
	}

	@Test
	void csvExport() throws Exception {
		Path f = dir.resolve("out.csv");
		CsvExporter.export(sample(), 8, f);
		List<String> lines = Files.readAllLines(f);
		assertEquals(3, lines.size());
		assertEquals("date,hours,minutes,seconds,total_hours,target_hours,difference_hours", lines.get(0));
		assertEquals("2024-01-02,6,0,0,6.0000,8.0000,-2.0000", lines.get(2));
	}

	@Test
	void parsesEditedTime() {
		assertEquals(Duration.ofSeconds(3600 + 2 * 60 + 3), LogStats.parse("1:02:03"));
		assertEquals(Duration.ofMinutes(90), LogStats.parse("1:30"));
		assertThrows(IllegalArgumentException.class, () -> LogStats.parse("1:75:00"));
		assertThrows(IllegalArgumentException.class, () -> LogStats.parse("abc"));
	}
}
