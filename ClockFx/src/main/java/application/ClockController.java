package application;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import application.jaxb.WorkingDayTime;
import application.jaxb.WorkingLog;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Accordion;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.TitledPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;

public class ClockController {

	private static final Logger LOG = Logger.getLogger(ClockController.class.getName());

	private static final javafx.util.Duration DISPLAY_INTERVAL = javafx.util.Duration.millis(200);
	private static final javafx.util.Duration SAVE_INTERVAL = javafx.util.Duration.seconds(60);

	@FXML
	Button bStartStop;

	@FXML
	Button bReset;

	@FXML
	TextField tfSeconds;

	@FXML
	TextField tfMinutes;

	@FXML
	TextField tfHours;

	@FXML
	TitledPane tpRecords;

	@FXML
	TitledPane tpStatitics;

	@FXML
	Accordion accordion;

	@FXML
	BarChart<String, Number> bChart;

	@FXML
	TableView<WorkingDayTime> tvWorkingDay;

	@FXML
	Label lStats;

	@FXML
	HBox clockRow;

	private double heightBeforeExpand = -1;

	private final ElapsedTimer timer = new ElapsedTimer();
	private final SimpleStringProperty displayText = new SimpleStringProperty("00:00:00");
	private final SimpleBooleanProperty running = new SimpleBooleanProperty(false);
	private final ObservableList<WorkingDayTime> rows = FXCollections.observableArrayList();

	private WorkingLogRepository repository;
	private Settings settings;
	private WorkingLog workingLog;
	/** The day the timer is currently accumulating into. */
	private LocalDate currentDay;

	private Timeline displayTimeline;
	private Timeline saveTimeline;

	public void initialize() {
		Path dir = Paths.get(System.getProperty("clockfx.dataDir", "."));
		repository = new WorkingLogRepository(dir.resolve("working.xml"));
		settings = Settings.load(dir.resolve("clockfx.properties"));

		workingLog = repository.load();
		currentDay = LocalDate.now();
		timer.set(workingLog.getDuration(currentDay));

		displayTimeline = new Timeline(new KeyFrame(DISPLAY_INTERVAL, e -> tick()));
		displayTimeline.setCycleCount(Animation.INDEFINITE);
		saveTimeline = new Timeline(new KeyFrame(SAVE_INTERVAL, e -> persist()));
		saveTimeline.setCycleCount(Animation.INDEFINITE);

		bStartStop.setOnAction(e -> toggle());
		bReset.setOnAction(e -> reset());
		accordion.expandedPaneProperty().addListener((o, oldV, newV) -> resizeSceneWindow());
		bStartStop.sceneProperty().addListener((o, oldScene, scene) -> {
			if (scene != null) {
				bindDigitFont(scene);
				scene.getAccelerators().put(new KeyCodeCombination(KeyCode.SPACE, KeyCombination.CONTROL_DOWN),
						this::toggle);
			}
		});

		buildTable();
		refreshDisplay();
		refreshViews();
	}

	public ReadOnlyStringProperty displayTextProperty() {
		return displayText;
	}

	public ReadOnlyBooleanProperty runningProperty() {
		return running;
	}

	private static final double EXPANDED_MIN_HEIGHT = 480;

	/** Grows the window when a pane opens (never shrinking it) and restores the previous height when all close. */
	private void resizeSceneWindow() {
		if (bStartStop.getScene() == null) {
			return;
		}
		javafx.stage.Window w = bStartStop.getScene().getWindow();
		if (accordion.getExpandedPane() != null) {
			if (heightBeforeExpand < 0) {
				heightBeforeExpand = w.getHeight();
			}
			if (w.getHeight() < EXPANDED_MIN_HEIGHT) {
				w.setHeight(EXPANDED_MIN_HEIGHT);
			}
		} else if (heightBeforeExpand >= 0) {
			w.setHeight(heightBeforeExpand);
			heightBeforeExpand = -1;
		}
	}

	/** Scales the clock digits with the available width. */
	private void bindDigitFont(javafx.scene.Scene scene) {
		javafx.beans.value.ChangeListener<Number> l = (o, a, width) -> {
			double size = Math.max(16, Math.min(72, (width.doubleValue() - 160) / 3 / 3.2));
			String style = "-fx-font-size: " + Math.round(size) + "px;";
			tfHours.setStyle(style);
			tfMinutes.setStyle(style);
			tfSeconds.setStyle(style);
		};
		scene.widthProperty().addListener(l);
		l.changed(null, 0, scene.getWidth());
	}

	/** Start, or stop if running. Saves on stop. */
	public void toggle() {
		if (timer.isRunning()) {
			timer.stop();
			displayTimeline.stop();
			saveTimeline.stop();
			persist();
			refreshViews();
		} else {
			currentDay = LocalDate.now();
			timer.start();
			displayTimeline.play();
			saveTimeline.play();
		}
		running.set(timer.isRunning());
		refreshDisplay();
	}

	private void reset() {
		Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Reset today's time to 00:00:00?", ButtonType.OK,
				ButtonType.CANCEL);
		confirm.setHeaderText(null);
		if (confirm.showAndWait().filter(b -> b == ButtonType.OK).isPresent()) {
			applyElapsed(Duration.ZERO);
		}
	}

	@FXML
	void editTime() {
		TextInputDialog dialog = new TextInputDialog(LogStats.format(timer.elapsed()));
		dialog.setTitle("Edit time");
		dialog.setHeaderText("Set today's time (HH:MM:SS)");
		Optional<String> result = dialog.showAndWait();
		if (result.isPresent()) {
			try {
				applyElapsed(LogStats.parse(result.get()));
			} catch (IllegalArgumentException e) {
				new Alert(Alert.AlertType.ERROR, "Invalid time: " + result.get() + " (use HH:MM:SS)").showAndWait();
			}
		}
	}

	private void applyElapsed(Duration d) {
		timer.set(d);
		persist();
		refreshDisplay();
		refreshViews();
	}

	@FXML
	void editSettings() {
		TextField target = new TextField(Double.toString(settings.getDailyTargetHours()));
		DatePicker start = new DatePicker(settings.getStartDate());
		start.setPromptText("first logged day");
		GridPane grid = new GridPane();
		grid.setHgap(10);
		grid.setVgap(10);
		grid.setPadding(new Insets(15));
		grid.addRow(0, new Label("Daily target (hours)"), target);
		grid.addRow(1, new Label("Start date"), start);
		Dialog<ButtonType> dialog = new Dialog<>();
		dialog.setTitle("Settings");
		dialog.getDialogPane().setContent(grid);
		dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
		if (dialog.showAndWait().filter(b -> b == ButtonType.OK).isPresent()) {
			try {
				double hours = Double.parseDouble(target.getText().trim().replace(',', '.'));
				if (hours <= 0 || hours > 24) {
					throw new NumberFormatException();
				}
				settings.setDailyTargetHours(hours);
				settings.setStartDate(start.getValue());
				settings.save();
				refreshViews();
			} catch (NumberFormatException e) {
				new Alert(Alert.AlertType.ERROR, "Daily target must be a number between 0 and 24.").showAndWait();
			}
		}
	}

	@FXML
	void exportCsv() {
		FileChooser chooser = new FileChooser();
		chooser.setTitle("Export history");
		chooser.setInitialFileName("working-log.csv");
		chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV", "*.csv"));
		java.io.File f = chooser.showSaveDialog(bStartStop.getScene().getWindow());
		if (f != null) {
			try {
				CsvExporter.export(workingLog, settings.getDailyTargetHours(), f.toPath());
			} catch (IOException e) {
				LOG.log(Level.SEVERE, "CSV export failed", e);
				new Alert(Alert.AlertType.ERROR, "Export failed: " + e.getMessage()).showAndWait();
			}
		}
	}

	/** Called on every display tick; also handles midnight rollover while running. */
	private void tick() {
		LocalDate today = LocalDate.now();
		if (!today.equals(currentDay)) {
			persist();
			timer.reset();
			currentDay = today;
			refreshViews();
		}
		refreshDisplay();
	}

	private void refreshDisplay() {
		Duration d = timer.elapsed();
		tfHours.setText(String.format("%02d", d.toHours()));
		tfMinutes.setText(String.format("%02d", d.toMinutesPart()));
		tfSeconds.setText(String.format("%02d", d.toSecondsPart()));
		displayText.set(LogStats.format(d));

		if (timer.isRunning()) {
			bStartStop.setText("Stop!");
			bStartStop.setId("buttonStop");
		} else if (d.isZero()) {
			bStartStop.setText("Start!");
			bStartStop.setId(null);
		} else {
			bStartStop.setText("Continue!");
			bStartStop.setId("buttonContinue");
		}
	}

	/** Writes the current day's elapsed time to working.xml. */
	private void persist() {
		Duration d = timer.elapsed();
		if (d.isZero() && !workingLog.getLog().containsKey(currentDay.toString())) {
			return;
		}
		workingLog.setDuration(currentDay, d);
		repository.save(workingLog);
	}

	/** Stops the timer and saves; call when the window closes. */
	public void shutdown() {
		if (timer.isRunning()) {
			timer.stop();
			displayTimeline.stop();
			saveTimeline.stop();
			running.set(false);
		}
		persist();
	}

	private void buildTable() {
		TableColumn<WorkingDayTime, LocalDate> day = new TableColumn<>("Day");
		day.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue().getDate()));
		day.setSortType(TableColumn.SortType.DESCENDING);
		TableColumn<WorkingDayTime, String> time = new TableColumn<>("Time");
		time.setCellValueFactory(c -> new SimpleStringProperty(LogStats.format(c.getValue().toDuration())));
		time.setSortable(false);
		TableColumn<WorkingDayTime, String> balance = new TableColumn<>("vs target");
		balance.setCellValueFactory(c -> new SimpleStringProperty(LogStats.format(
				c.getValue().toDuration().minusSeconds(Math.round(settings.getDailyTargetHours() * 3600)))));
		balance.setSortable(false);
		tvWorkingDay.getColumns().setAll(day, time, balance);
		tvWorkingDay.setItems(rows);
		tvWorkingDay.getSortOrder().setAll(day);
	}

	/** Reloads the table, summary and chart from the in-memory log. */
	private void refreshViews() {
		LocalDate today = LocalDate.now();
		LocalDate start = settings.effectiveStartDate(workingLog.firstDay(), today);

		rows.setAll(workingLog.entries());
		tvWorkingDay.refresh();
		tvWorkingDay.sort();

		LogStats s = new LogStats(workingLog, start, today, settings.getDailyTargetHours());
		lStats.setText(String.format("Total %s | Avg/day %s | Best %s%s | Balance %s (%d days)", LogStats.format(s.total),
				LogStats.format(s.average), LogStats.format(s.longest), s.longestDay == null ? "" : " on " + s.longestDay,
				LogStats.format(s.balance()), s.daysWorked));

		loadChartData(start, today);
	}

	private void loadChartData(LocalDate start, LocalDate today) {
		XYChart.Series<String, Number> expected = new XYChart.Series<>();
		expected.setName("Total Hours");
		XYChart.Series<String, Number> effective = new XYChart.Series<>();
		effective.setName("Effective Hours");

		Map<YearMonth, Integer> days = WorkingDays.countByMonth(start, today);
		Map<YearMonth, Double> worked = workingLog.getHoursByMonth();
		Set<YearMonth> months = new HashSet<>(days.keySet());
		months.addAll(worked.keySet());
		months.stream().sorted().forEach(m -> {
			expected.getData().add(new XYChart.Data<>(m.toString(),
					(Number) (days.getOrDefault(m, 0) * settings.getDailyTargetHours())));
			effective.getData().add(new XYChart.Data<>(m.toString(), (Number) worked.getOrDefault(m, 0.0)));
		});

		bChart.getData().clear();
		bChart.getData().add(expected);
		bChart.getData().add(effective);
		bChart.getXAxis().setLabel("Month");
		bChart.getYAxis().setLabel("Hours");
	}
}
