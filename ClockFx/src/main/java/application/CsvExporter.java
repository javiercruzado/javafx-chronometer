package application;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

import application.jaxb.WorkingDayTime;
import application.jaxb.WorkingLog;

public final class CsvExporter {

	private CsvExporter() {
	}

	public static void export(WorkingLog log, double dailyTargetHours, Path target) throws IOException {
		try (Writer w = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
			w.write("date,hours,minutes,seconds,total_hours,target_hours,difference_hours\n");
			for (WorkingDayTime e : log.entries()) {
				double total = e.getTotalHours();
				w.write(String.format(Locale.ROOT, "%s,%d,%d,%d,%.4f,%.4f,%.4f%n", e.getDate(), e.getHours(),
						e.getMinutes(), e.getSeconds(), total, dailyTargetHours, total - dailyTargetHours));
			}
		}
	}
}
