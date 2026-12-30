package application;

import java.awt.AWTException;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.imageio.ImageIO;

import javafx.application.Platform;
import javafx.stage.Stage;

/** System tray icon: shows elapsed time as tooltip, toggles the window and the timer. */
public class TrayIntegration {

	private static final Logger LOG = Logger.getLogger(TrayIntegration.class.getName());

	private TrayIntegration() {
	}

	/** Installs the tray icon if the platform supports it; returns it or null. */
	public static TrayIcon install(Stage stage, ClockController controller) {
		if (!SystemTray.isSupported()) {
			return null;
		}
		try {
			TrayIcon icon = new TrayIcon(ImageIO.read(TrayIntegration.class.getResource("/javafx.png")), "Clock");
			icon.setImageAutoSize(true);

			PopupMenu menu = new PopupMenu();
			MenuItem show = new MenuItem("Show / Hide");
			show.addActionListener(e -> Platform.runLater(() -> toggleWindow(stage)));
			MenuItem startStop = new MenuItem("Start / Stop");
			startStop.addActionListener(e -> Platform.runLater(controller::toggle));
			MenuItem quit = new MenuItem("Quit");
			quit.addActionListener(e -> Platform.runLater(() -> {
				stage.close();
			}));
			menu.add(show);
			menu.add(startStop);
			menu.addSeparator();
			menu.add(quit);
			icon.setPopupMenu(menu);
			icon.addActionListener(e -> Platform.runLater(() -> toggleWindow(stage)));

			controller.displayTextProperty().addListener((o, a, text) -> icon.setToolTip("Clock " + text));
			SystemTray.getSystemTray().add(icon);
			return icon;
		} catch (AWTException | java.io.IOException | RuntimeException e) {
			LOG.log(Level.WARNING, "System tray not available", e);
			return null;
		}
	}

	public static void remove(TrayIcon icon) {
		if (icon != null) {
			SystemTray.getSystemTray().remove(icon);
		}
	}

	private static void toggleWindow(Stage stage) {
		if (stage.isShowing() && !stage.isIconified()) {
			stage.setIconified(true);
		} else {
			stage.setIconified(false);
			stage.show();
			stage.toFront();
		}
	}
}
