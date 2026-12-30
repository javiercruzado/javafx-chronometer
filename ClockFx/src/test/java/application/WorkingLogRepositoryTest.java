package application;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import application.jaxb.WorkingLog;

class WorkingLogRepositoryTest {

	@TempDir
	Path dir;

	@Test
	void missingFileGivesEmptyLog() {
		WorkingLog wl = new WorkingLogRepository(dir.resolve("working.xml")).load();
		assertTrue(wl.getLog().isEmpty());
	}

	@Test
	void roundTrip() {
		WorkingLogRepository repo = new WorkingLogRepository(dir.resolve("working.xml"));
		WorkingLog wl = new WorkingLog();
		wl.setDuration(LocalDate.of(2020, 3, 5), Duration.ofSeconds(3 * 3600 + 25 * 60 + 7));
		assertTrue(repo.save(wl));

		WorkingLog back = repo.load();
		assertEquals(Duration.ofSeconds(3 * 3600 + 25 * 60 + 7), back.getDuration(LocalDate.of(2020, 3, 5)));
		assertEquals(1, dir.toFile().list().length, "no temp files left behind");
	}

	@Test
	void readsLegacyFormat() throws Exception {
		Path f = dir.resolve("working.xml");
		Files.writeString(f, "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><workinglog><log><entry>"
				+ "<key>2016-01-28</key><value><date>20160128</date><hours>4</hours><minutes>9</minutes>"
				+ "<seconds>7</seconds></value></entry></log></workinglog>");
		WorkingLog wl = new WorkingLogRepository(f).load();
		assertEquals(Duration.ofSeconds(4 * 3600 + 9 * 60 + 7), wl.getDuration(LocalDate.of(2016, 1, 28)));
		assertEquals(LocalDate.of(2016, 1, 28), wl.firstDay());
	}

	@Test
	void savedFileKeepsLegacyElements() throws Exception {
		Path f = dir.resolve("working.xml");
		WorkingLogRepository repo = new WorkingLogRepository(f);
		WorkingLog wl = new WorkingLog();
		wl.setDuration(LocalDate.of(2016, 1, 28), Duration.ofHours(1));
		repo.save(wl);
		String xml = Files.readString(f);
		assertTrue(xml.contains("<key>2016-01-28</key>"));
		assertTrue(xml.contains("<date>20160128</date>"));
	}

	@Test
	void corruptFileIsBackedUp() throws Exception {
		Path f = dir.resolve("working.xml");
		Files.writeString(f, "not xml");
		WorkingLog wl = new WorkingLogRepository(f).load();
		assertTrue(wl.getLog().isEmpty());
		assertTrue(Files.exists(dir.resolve("working.xml.corrupt")));
	}

	@Test
	void hoursAreGroupedByYearMonth() {
		WorkingLog wl = new WorkingLog();
		wl.setDuration(LocalDate.of(2016, 1, 5), Duration.ofHours(2));
		wl.setDuration(LocalDate.of(2017, 1, 5), Duration.ofHours(3));
		wl.setDuration(LocalDate.of(2017, 1, 6), Duration.ofMinutes(30));
		assertEquals(2.0, wl.getHoursByMonth().get(YearMonth.of(2016, 1)), 1e-9);
		assertEquals(3.5, wl.getHoursByMonth().get(YearMonth.of(2017, 1)), 1e-9);
	}
}
