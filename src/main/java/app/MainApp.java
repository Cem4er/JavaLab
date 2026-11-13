package app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import view.MainView;
import controller.MainController;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) {

        MainView mainView = new MainView();

        MainController controller = new MainController(mainView);

        Scene scene = new Scene(mainView.getRoot(), 1100, 650);

        stage.setTitle("Бронирование Комнат");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}