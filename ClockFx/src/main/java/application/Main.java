package application;

import java.awt.TrayIcon;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class Main extends Application {

	private ClockController controller;
	private TrayIcon trayIcon;

	@Override
	public void start(Stage primaryStage) throws Exception {
		FXMLLoader loader = new FXMLLoader(getClass().getResource("Clock.fxml"));
		VBox root = loader.load();
		controller = loader.getController();

		primaryStage.setTitle("Clock");
		primaryStage.getIcons().add(new Image("javafx.png"));
		Scene scene = new Scene(root, 480, 175);
		scene.getStylesheets().add(getClass().getResource("application.css").toExternalForm());
		primaryStage.setScene(scene);
		primaryStage.setMinWidth(360);
		primaryStage.setMinHeight(175);
		// Closing the window saves the current time.
		primaryStage.setOnHidden(e -> controller.shutdown());
		primaryStage.show();

		trayIcon = TrayIntegration.install(primaryStage, controller);
	}

	@Override
	public void stop() {
		TrayIntegration.remove(trayIcon);
		if (controller != null) {
			controller.shutdown();
		}
	}

	public static void main(String[] args) {
		launch(args);
	}
}
