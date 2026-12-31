package application.jaxb;

import java.time.Duration;
import java.time.LocalDate;
import java.time.Month;

import javax.xml.bind.annotation.XmlRootElement;

@XmlRootElement(name = "workingdaytime")
public class WorkingDayTime {
	private Long seconds = 0L;
	private Long minutes = 0L;
	private Long hours = 0L;
	private LocalDate date;

	public WorkingDayTime() {
	}

	public static WorkingDayTime of(LocalDate date, Duration duration) {
		WorkingDayTime t = new WorkingDayTime();
		t.setDate(date);
		t.setDuration(duration);
		return t;
	}

	public Long getSeconds() {
		return seconds;
	}

	public void setSeconds(Long seconds) {
		this.seconds = seconds;
	}

	public Long getMinutes() {
		return minutes;
	}

	public void setMinutes(Long minutes) {
		this.minutes = minutes;
	}

	public Long getHours() {
		return hours;
	}

	public void setHours(Long hours) {
		this.hours = hours;
	}

	public LocalDate getDate() {
		return date;
	}

	public void setDate(LocalDate date) {
		this.date = date;
	}

	/** Sets hours/minutes/seconds (the persisted format) from a duration. */
	public void setDuration(Duration d) {
		hours = d.toHours();
		minutes = (long) d.toMinutesPart();
		seconds = (long) d.toSecondsPart();
	}

	/** Not a JAXB property (no setter pair with this name in bean terms). */
	public Duration toDuration() {
		return Duration.ofHours(n(hours)).plusMinutes(n(minutes)).plusSeconds(n(seconds));
	}

	public double getTotalHours() {
		return toDuration().toSeconds() / 3600.0;
	}

	public Month getMonth() {
		return date.getMonth();
	}

	private static long n(Long v) {
		return v == null ? 0 : v;
	}
}
