package app;

import api.HttpApiClient;
import controller.MainController;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import service.RemoteBookingService;
import view.MainView;

public class MainApp extends Application {
    private MainController mainController;

    @Override
    public void start(Stage stage) {
        MainView mainView = new MainView();
        HttpApiClient apiClient = new HttpApiClient();
        RemoteBookingService bookingService = new RemoteBookingService(apiClient);
        mainController = new MainController(mainView, bookingService, apiClient);
        Scene scene = new Scene(mainView.getRoot(), 1100, 650);
        stage.setTitle("Бронирование комнат — REST-клиент");
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        if (mainController != null) {
            mainController.dispose();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
