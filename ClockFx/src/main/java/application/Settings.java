package application;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/** User settings persisted in a small properties file. */
public class Settings {

	public static final double DEFAULT_DAILY_TARGET_HOURS = 8;
	private static final Logger LOG = Logger.getLogger(Settings.class.getName());

	private final Path file;
	private double dailyTargetHours = DEFAULT_DAILY_TARGET_HOURS;
	/** Null means "derive from the first logged day". */
	private LocalDate startDate;

	public Settings(Path file) {
		this.file = file;
	}

	public static Settings load(Path file) {
		Settings s = new Settings(file);
		if (Files.exists(file)) {
			Properties p = new Properties();
			try (InputStream in = Files.newInputStream(file)) {
				p.load(in);
				s.dailyTargetHours = Double.parseDouble(p.getProperty("dailyTargetHours", "8"));
				if (s.dailyTargetHours <= 0) {
					s.dailyTargetHours = DEFAULT_DAILY_TARGET_HOURS;
				}
				String sd = p.getProperty("startDate");
				s.startDate = sd == null || sd.isBlank() ? null : LocalDate.parse(sd.trim());
			} catch (IOException | NumberFormatException | DateTimeParseException e) {
				LOG.log(Level.WARNING, "Invalid settings file " + file + ", using defaults", e);
				s.dailyTargetHours = DEFAULT_DAILY_TARGET_HOURS;
				s.startDate = null;
			}
		}
		return s;
	}

	public void save() {
		Properties p = new Properties();
		p.setProperty("dailyTargetHours", Double.toString(dailyTargetHours));
		if (startDate != null) {
			p.setProperty("startDate", startDate.toString());
		}
		try (OutputStream out = Files.newOutputStream(file)) {
			p.store(out, "ClockFx settings");
		} catch (IOException e) {
			LOG.log(Level.SEVERE, "Cannot save settings " + file, e);
		}
	}

	public double getDailyTargetHours() {
		return dailyTargetHours;
	}

	public void setDailyTargetHours(double h) {
		this.dailyTargetHours = h;
	}

	public LocalDate getStartDate() {
		return startDate;
	}

	public void setStartDate(LocalDate startDate) {
		this.startDate = startDate;
	}

	/** Configured start date, else the first logged day, else today. */
	public LocalDate effectiveStartDate(LocalDate firstLoggedDay, LocalDate today) {
		if (startDate != null) {
			return startDate;
		}
		return firstLoggedDay != null ? firstLoggedDay : today;
	}
}
