package ui;

import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.util.StringConverter;
import model.Booking;
import model.ErrorBooking;
import model.MeetingRecords;
import model.PastBooking;
import model.RegularBooking;
import service.BookingService;

public class MainController {

    @FXML private Label statusLabel;
    @FXML private TableView<MeetingRecords> bookingsTable;
    
    @FXML private TableColumn<MeetingRecords, Integer> idCol;
    @FXML private TableColumn<MeetingRecords, String> typeCol;
    @FXML private TableColumn<MeetingRecords, Integer> roomCol;
    @FXML private TableColumn<MeetingRecords, String> employeeCol;
    @FXML private TableColumn<MeetingRecords, LocalDate> dateCol;
    @FXML private TableColumn<MeetingRecords, LocalTime> startCol;
    @FXML private TableColumn<MeetingRecords, LocalTime> endCol;
    @FXML private TableColumn<MeetingRecords, String> extraCol;

    private final BookingService bookingService = new BookingService();
    private final ObservableList<MeetingRecords> tableData = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        bookingsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        bookingsTable.setEditable(true);

        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));

        // --- КОМНАТА (Редактируемая для разрешенных типов) ---
        roomCol.setCellValueFactory(new PropertyValueFactory<>("room"));
        roomCol.setCellFactory(column -> new TextFieldTableCell<>(new StringConverter<>() {
            @Override public String toString(Integer obj) { return obj != null ? obj.toString() : ""; }
            @Override public Integer fromString(String str) {
                try { return Integer.parseInt(str); } catch (Exception e) { return 0; }
            }
        }) {
            @Override
            public void startEdit() {
                if (isEditableRecord(getTableRow().getItem())) super.startEdit();
            }
        });
        roomCol.setOnEditCommit(event -> {
            MeetingRecords record = event.getRowValue();
            if (record instanceof Booking b) {
                b.setRoom(event.getNewValue());
                statusLabel.setText("Изменения не сохранены");
            }
        });

        // --- СОТРУДНИК ---
        employeeCol.setCellValueFactory(new PropertyValueFactory<>("employee"));
        employeeCol.setCellFactory(column -> new TextFieldTableCell<>() {
            @Override
            public void startEdit() {
                if (isEditableRecord(getTableRow().getItem())) super.startEdit();
            }
        });
        employeeCol.setOnEditCommit(event -> {
            MeetingRecords record = event.getRowValue();
            if (record instanceof Booking b) {
                b.setEmployee(event.getNewValue());
                statusLabel.setText("Изменения не сохранены");
            }
        });

        // --- ДАТА ---
        dateCol.setCellValueFactory(new PropertyValueFactory<>("date"));
        dateCol.setCellFactory(column -> new TextFieldTableCell<>(new StringConverter<>() {
            @Override public String toString(LocalDate date) { return date != null ? date.toString() : ""; }
            @Override public LocalDate fromString(String str) {
                try { return LocalDate.parse(str); } catch (Exception e) { return LocalDate.now(); }
            }
        }) {
            @Override
            public void startEdit() {
                if (isEditableRecord(getTableRow().getItem())) super.startEdit();
            }
        });
        dateCol.setOnEditCommit(event -> {
            MeetingRecords record = event.getRowValue();
            if (record instanceof Booking b) {
                b.setDate(event.getNewValue());
                statusLabel.setText("Изменения не сохранены");
            }
        });

        // --- НАЧАЛО ---
        startCol.setCellValueFactory(new PropertyValueFactory<>("startTime"));
        startCol.setCellFactory(column -> new TextFieldTableCell<>(new StringConverter<>() {
            @Override public String toString(LocalTime time) { return time != null ? time.toString() : ""; }
            @Override public LocalTime fromString(String str) {
                try { return LocalTime.parse(str); } catch (Exception e) { return LocalTime.of(0,0); }
            }
        }) {
            @Override
            public void startEdit() {
                if (isEditableRecord(getTableRow().getItem())) super.startEdit();
            }
        });
        startCol.setOnEditCommit(event -> {
            MeetingRecords record = event.getRowValue();
            if (record instanceof Booking b) {
                b.setStart(event.getNewValue());
                statusLabel.setText("Изменения не сохранены");
            }
        });

        // --- КОНЕЦ ---
        endCol.setCellValueFactory(new PropertyValueFactory<>("endTime"));
        endCol.setCellFactory(column -> new TextFieldTableCell<>(new StringConverter<>() {
            @Override public String toString(LocalTime time) { return time != null ? time.toString() : ""; }
            @Override public LocalTime fromString(String str) {
                try { return LocalTime.parse(str); } catch (Exception e) { return LocalTime.of(0,0); }
            }
        }) {
            @Override
            public void startEdit() {
                if (isEditableRecord(getTableRow().getItem())) super.startEdit();
            }
        });
        endCol.setOnEditCommit(event -> {
            MeetingRecords record = event.getRowValue();
            if (record instanceof Booking b) {
                b.setEnd(event.getNewValue());
                statusLabel.setText("Изменения не сохранены");
            }
        });

        // Тип брони
        typeCol.setCellValueFactory(cellData -> {
            MeetingRecords record = cellData.getValue();
            String type = switch (record) {
                case RegularBooking ignored -> "Регулярная";
                case PastBooking ignored -> "Прошедшая (RO)";
                case ErrorBooking ignored -> "Ошибка";
                default -> "Обычная";
            };
            return new javafx.beans.property.SimpleStringProperty(type);
        });

        // Последняя колонка (дни недели / дни по дате / ошибки)
        extraCol.setCellValueFactory(cellData -> {
            MeetingRecords record = cellData.getValue();
            if (record instanceof RegularBooking reg) {
                return new javafx.beans.property.SimpleStringProperty(formatDaysToRussian(reg.getWeekdays()));
            } else if (record instanceof ErrorBooking err) {
                return new javafx.beans.property.SimpleStringProperty("Ошибка: " + err.errorMessage());
            } else {
                LocalDate date = record.getDate();
                if (date != null) {
                    return new javafx.beans.property.SimpleStringProperty(getRussianDayOfWeek(date.getDayOfWeek()));
                }
            }
            return new javafx.beans.property.SimpleStringProperty("-");
        });

        bookingsTable.setItems(tableData);
        loadDataAsync();
    }

    // Проверка: можно ли редактировать запись (прошедшие и с ошибкой редактировать нельзя)
    private boolean isEditableRecord(MeetingRecords record) {
        if (record instanceof PastBooking || record instanceof ErrorBooking) {
            statusLabel.setText("Редактирование запрещено (прошедшая бронь или ошибка)");
            return false;
        }
        return true;
    }

    private String getRussianDayOfWeek(DayOfWeek day) {
        return switch (day) {
            case MONDAY -> "Пн";
            case TUESDAY -> "Вт";
            case WEDNESDAY -> "Ср";
            case THURSDAY -> "Чт";
            case FRIDAY -> "Пт";
            case SATURDAY -> "Сб";
            case SUNDAY -> "Вс";
        };
    }

    private String formatDaysToRussian(List<DayOfWeek> days) {
        if (days == null || days.isEmpty()) return "-";
        List<String> rusDays = new ArrayList<>();
        for (DayOfWeek day : days) {
            rusDays.add(getRussianDayOfWeek(day));
        }
        return String.join(", ", rusDays);
    }

    @FXML
    private void onSaveClick() {
        try {
            bookingService.saveToFile("data.csv");
            statusLabel.setText("Успешно сохранено в data.csv");
            bookingsTable.refresh();
        } catch (IOException e) {
            showAlert("Ошибка сохранения", e.getMessage());
        }
    }

    @FXML
    private void onRefreshClick() {
        loadDataAsync();
    }

    @FXML
    private void onDeleteClick() {
        MeetingRecords selected = bookingsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Внимание", "Выберите запись для удаления в таблице.");
            return;
        }
        tableData.remove(selected);
        bookingService.getRecords().remove(selected);
        onSaveClick(); // Автоматически сохраняем файл после удаления
        statusLabel.setText("Запись удалена");
    }

    private void loadDataAsync() {
        statusLabel.setText("Загрузка данных...");

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                bookingService.loadFromFile("data.csv");
                return null;
            }
        };

        task.setOnSucceeded(e -> {
            tableData.setAll(bookingService.getRecords());
            statusLabel.setText("Загружено записей: " + tableData.size());
            bookingsTable.getSelectionModel().clearSelection();
        });

        task.setOnFailed(e -> {
            statusLabel.setText("Ошибка чтения файла");
            showAlert("Ошибка", "Не удалось прочитать data.csv");
        });

        new Thread(task).start();
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}