package application;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;

import org.junit.jupiter.api.Test;

class WorkingDaysTest {

	@Test
	void countsWeekdaysInclusive() {
		// 2024-01-01 is a Monday
		assertEquals(5, WorkingDays.count(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 7)));
		assertEquals(1, WorkingDays.count(LocalDate.of(2024, 1, 5), LocalDate.of(2024, 1, 5)));
		assertEquals(0, WorkingDays.count(LocalDate.of(2024, 1, 6), LocalDate.of(2024, 1, 7)));
		assertEquals(0, WorkingDays.count(LocalDate.of(2024, 1, 8), LocalDate.of(2024, 1, 1)));
	}

	@Test
	void sameMonthInDifferentYearsIsNotMixed() {
		Map<YearMonth, Integer> m = WorkingDays.countByMonth(LocalDate.of(2023, 12, 1), LocalDate.of(2024, 12, 31));
		assertEquals(21, m.get(YearMonth.of(2023, 12)));
		assertEquals(22, m.get(YearMonth.of(2024, 12)));
		assertEquals(13, m.size());
	}
}
