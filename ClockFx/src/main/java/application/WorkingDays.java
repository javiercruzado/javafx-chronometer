package application;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.TreeMap;

public final class WorkingDays {

	private WorkingDays() {
	}

	public static boolean isWorkingDay(LocalDate d) {
		return d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY;
	}

	/** Monday-Friday days per year+month in [start, end], both inclusive. */
	public static Map<YearMonth, Integer> countByMonth(LocalDate start, LocalDate end) {
		Map<YearMonth, Integer> result = new TreeMap<YearMonth, Integer>();
		for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
			if (isWorkingDay(d)) {
				result.merge(YearMonth.from(d), 1, Integer::sum);
			}
		}
		return result;
	}

	public static int count(LocalDate start, LocalDate end) {
		return countByMonth(start, end).values().stream().mapToInt(Integer::intValue).sum();
	}
}
