package application;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import application.jaxb.WorkingDayTime;
import application.jaxb.WorkingLog;

/** Summary statistics over the working log. */
public class LogStats {

	public final int daysWorked;
	public final Duration total;
	public final Duration average;
	public final Duration longest;
	public final LocalDate longestDay;
	public final Duration expected;

	public LogStats(WorkingLog log, LocalDate start, LocalDate today, double dailyTargetHours) {
		List<WorkingDayTime> entries = log.entries();
		Duration sum = Duration.ZERO;
		Duration best = Duration.ZERO;
		LocalDate bestDay = null;
		int days = 0;
		for (WorkingDayTime e : entries) {
			Duration d = e.toDuration();
			if (d.isZero()) {
				continue;
			}
			days++;
			sum = sum.plus(d);
			if (d.compareTo(best) > 0) {
				best = d;
				bestDay = e.getDate();
			}
		}
		daysWorked = days;
		total = sum;
		average = days == 0 ? Duration.ZERO : sum.dividedBy(days);
		longest = best;
		longestDay = bestDay;
		expected = Duration.ofSeconds(Math.round(WorkingDays.count(start, today) * dailyTargetHours * 3600));
	}

	/** Worked minus expected; negative when behind target. */
	public Duration balance() {
		return total.minus(expected);
	}

	public static String format(Duration d) {
		long s = Math.abs(d.getSeconds());
		return String.format("%s%d:%02d:%02d", d.isNegative() ? "-" : "", s / 3600, (s / 60) % 60, s % 60);
	}

	/** Parses "H:MM:SS", "H:MM" or "H" (hours may exceed 24). */
	public static Duration parse(String text) {
		String[] parts = text.trim().split(":");
		if (parts.length == 0 || parts.length > 3) {
			throw new IllegalArgumentException("Expected HH:MM:SS");
		}
		long[] v = new long[3];
		for (int i = 0; i < parts.length; i++) {
			v[i] = Long.parseLong(parts[i].trim());
			if (v[i] < 0 || (i > 0 && v[i] > 59)) {
				throw new IllegalArgumentException("Out of range: " + parts[i]);
			}
		}
		return Duration.ofHours(v[0]).plusMinutes(v[1]).plusSeconds(v[2]);
	}
}
