package ui;

import java.io.IOException;
import java.net.URL;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(MainApp.class.getResource("/ui/main-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 1000, 600);

        // Безопасное подключение тёмной темы (без падения, если файла нет)
        URL cssUrl = MainApp.class.getResource("/ui/dark-theme.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        } else {
            System.out.println("Внимание: файл dark-theme.css не найден в ресурсах!");
        }

        stage.setTitle("Бронирование переговорных");
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}