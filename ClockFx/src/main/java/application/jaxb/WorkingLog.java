package application.jaxb;

import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import javax.xml.bind.annotation.XmlRootElement;

@XmlRootElement(name = "workinglog")
public class WorkingLog {

	private HashMap<String, WorkingDayTime> log = new HashMap<String, WorkingDayTime>();

	public HashMap<String, WorkingDayTime> getLog() {
		return log;
	}

	public void setLog(HashMap<String, WorkingDayTime> log) {
		this.log = log == null ? new HashMap<String, WorkingDayTime>() : log;
	}

	public void addWorkingDate(WorkingDayTime value) {
		log.put(value.getDate().toString(), value);
	}

	public Duration getDuration(LocalDate day) {
		WorkingDayTime t = log.get(day.toString());
		return t == null ? Duration.ZERO : t.toDuration();
	}

	public void setDuration(LocalDate day, Duration duration) {
		WorkingDayTime t = log.get(day.toString());
		if (t == null) {
			addWorkingDate(WorkingDayTime.of(day, duration));
		} else {
			t.setDuration(duration);
		}
	}

	/** Entries sorted by date, oldest first. */
	public List<WorkingDayTime> entries() {
		List<WorkingDayTime> list = new ArrayList<WorkingDayTime>(log.values());
		list.sort(Comparator.comparing(WorkingDayTime::getDate));
		return list;
	}

	/** Earliest logged day, or null if the log is empty. */
	public LocalDate firstDay() {
		return log.values().stream().map(WorkingDayTime::getDate).min(Comparator.naturalOrder()).orElse(null);
	}

	/** Worked hours grouped by year+month, so the same month in different years is not mixed. */
	public Map<YearMonth, Double> getHoursByMonth() {
		Map<YearMonth, Double> map = new TreeMap<YearMonth, Double>();
		for (WorkingDayTime v : log.values()) {
			map.merge(YearMonth.from(v.getDate()), v.getTotalHours(), Double::sum);
		}
		return map;
	}
}
