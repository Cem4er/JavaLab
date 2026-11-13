package controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Alert;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import model.*;
import view.MainView;
import view.BookingDialog;

import StorageUtil.AppSettings;
import StorageUtil.CsvReader;
import StorageUtil.CsvWriter;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class MainController {

    private final MainView view;

    private final ObservableList<MeetingRecords> bookings =
            FXCollections.observableArrayList();

    private final CsvReader csvReader = new CsvReader();
    private final CsvWriter csvWriter = new CsvWriter();

    public MainController(MainView view) {
        this.view = view;

        configureTable();
        configureButtons();
        loadLastCsv();
    }

    private void configureTable() {
        view.getIdColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        String.valueOf(cell.getValue().getId())
                )
        );

        view.getTypeColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        getRecordType(cell.getValue())
                )
        );

        view.getRoomColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        String.valueOf(cell.getValue().getRoom())
                )
        );

        view.getEmployeeColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        cell.getValue().getEmployee()
                )
        );

        view.getDateColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        cell.getValue().getDate()
                                .format(MeetingRecords.DATE_FORMATTER)
                )
        );

        view.getStartColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        cell.getValue().getStartTime()
                                .format(MeetingRecords.TIME_FORMATTER)
                )
        );

        view.getEndColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        cell.getValue().getEndTime()
                                .format(MeetingRecords.TIME_FORMATTER)
                )
        );

        view.getExtraColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        getExtraInfo(cell.getValue())
                )
        );

        view.getBookingsTable().setItems(bookings);

        view.getBookingsTable()
                .getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    view.getEditButton().setDisable(
                            !(newValue instanceof Editable)
                    );

                    view.getDeleteButton().setDisable(newValue == null);
                });
    }

    private String getRecordType(MeetingRecords record) {
        if (record instanceof RegularBooking) {
            return "Регулярная";
        }

        if (record instanceof PastBooking) {
            return "Прошлая";
        }

        if (record instanceof Booking) {
            return "Обычная";
        }

        return "Неизвестно";
    }

    private String getExtraInfo(MeetingRecords record) {
        if (record instanceof RegularBooking regularBooking) {
            return regularBooking.getWeekdays()
                    .stream()
                    .map(day -> switch (day) {
                        case MONDAY -> "Понедельник";
                        case TUESDAY -> "Вторник";
                        case WEDNESDAY -> "Среда";
                        case THURSDAY -> "Четверг";
                        case FRIDAY -> "Пятница";
                        case SATURDAY -> "Суббота";
                        case SUNDAY -> "Воскресенье";
                    })
                    .collect(Collectors.joining(", "));
        }

        return "—";
    }

    private void configureButtons() {
        view.getAddButton().setOnAction(event -> addBooking());
        view.getEditButton().setOnAction(event -> editBooking());
        view.getDeleteButton().setOnAction(event -> deleteSelected());
        view.getLoadButton().setOnAction(event -> loadCsv());
        view.getSaveButton().setOnAction(event -> saveCsv());
    }

    private void addBooking() {
        BookingDialog bookingDialog = new BookingDialog(
                getWindow(),
                null,
                bookings
        );

        bookingDialog.showAndWait().ifPresent(newBooking -> {
            bookings.add(newBooking);

            view.getStatusLabel().setText(
                    "Бронь добавлена"
            );
        });
    }

    private void editBooking() {
        MeetingRecords selected = view.getBookingsTable()
                .getSelectionModel()
                .getSelectedItem();

        if (!(selected instanceof Editable)) {
            return;
        }

        BookingDialog bookingDialog = new BookingDialog(
                getWindow(),
                selected,
                bookings
        );

        bookingDialog.showAndWait().ifPresent(updatedBooking -> {
            int index = bookings.indexOf(selected);

            bookings.set(index, updatedBooking);

            view.getStatusLabel().setText(
                    "Бронь изменена"
            );
        });
    }

    private void deleteSelected() {
        MeetingRecords selected = view.getBookingsTable()
                .getSelectionModel()
                .getSelectedItem();

        if (selected == null) {
            return;
        }

        bookings.remove(selected);

        view.getStatusLabel().setText(
                "Бронь удалена"
        );
    }

    private void loadCsv() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Выберите CSV-файл");

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "CSV files",
                        "*.csv"
                )
        );

        File file = fileChooser.showOpenDialog(getWindow());

        if (file == null) {
            return;
        }

        try {
            List<MeetingRecords> records =
                    csvReader.readFile(file.getAbsolutePath());

            bookings.setAll(records);

            AppSettings.saveLastFile(file.getAbsolutePath());

            view.getStatusLabel().setText(
                    "Файл загружен: " + file.getName()
            );

            if (!csvReader.getErrors().isEmpty()) {
                showError(
                        "Ошибки при загрузке",
                        String.join("\n", csvReader.getErrors())
                );
            }

        } catch (IOException ex) {
            showError(
                    "Ошибка загрузки",
                    "Не удалось прочитать файл:\n" + ex.getMessage()
            );
        }
    }

    private void loadLastCsv() {
        String lastFile = AppSettings.getLastFile();

        if (lastFile == null) {
            return;
        }

        File file = new File(lastFile);

        if (!file.exists()) {
            return;
        }

        try {
            List<MeetingRecords> records =
                    csvReader.readFile(file.getAbsolutePath());

            bookings.setAll(records);

            view.getStatusLabel().setText(
                    "Загружен последний файл: " + file.getName()
            );

            if (!csvReader.getErrors().isEmpty()) {
                showError(
                        "Ошибки при загрузке",
                        String.join("\n", csvReader.getErrors())
                );
            }

        } catch (IOException ex) {
            showError(
                    "Ошибка загрузки",
                    "Не удалось загрузить последний файл:\n"
                            + ex.getMessage()
            );
        }
    }

    private void saveCsv() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Сохранить бронь");

        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "CSV files",
                        "*.csv"
                )
        );

        File file = fileChooser.showSaveDialog(getWindow());

        if (file == null) {
            return;
        }

        try {
            csvWriter.writeFile(
                    file.getAbsolutePath(),
                    bookings
            );

            AppSettings.saveLastFile(file.getAbsolutePath());

            view.getStatusLabel().setText(
                    "Файл сохранён: " + file.getName()
            );

        } catch (IOException ex) {
            showError(
                    "Ошибка сохранения",
                    "Не удалось сохранить файл:\n" + ex.getMessage()
            );
        }
    }

    private Window getWindow() {
        return view.getRoot().getScene().getWindow();
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
