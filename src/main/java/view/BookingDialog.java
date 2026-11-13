package view;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;

import model.*;

import java.time.DayOfWeek;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class BookingDialog {

    private final Dialog<MeetingRecords> dialog = new Dialog<>();

    private final ComboBox<String> typeBox = new ComboBox<>();

    private final TextField idField = new TextField();
    private final TextField roomField = new TextField();
    private final TextField employeeField = new TextField();

    private final DatePicker datePicker = new DatePicker();

    private final TextField startField = new TextField();
    private final TextField endField = new TextField();

    private final CheckBox monday = new CheckBox("Понедельник");
    private final CheckBox tuesday = new CheckBox("Вторник");
    private final CheckBox wednesday = new CheckBox("Среда");
    private final CheckBox thursday = new CheckBox("Четверг");
    private final CheckBox friday = new CheckBox("Пятница");
    private final CheckBox saturday = new CheckBox("Суббота");
    private final CheckBox sunday = new CheckBox("Воскресенье");

    private final List<CheckBox> weekdayBoxes = List.of(
            monday, tuesday, wednesday, thursday,
            friday, saturday, sunday
    );

    private final MeetingRecords original;
    private final List<MeetingRecords> existingBookings;

    public BookingDialog(
            Window owner,
            MeetingRecords original,
            List<MeetingRecords> existingBookings
    ) {
        this.original = original;
        this.existingBookings = existingBookings;

        dialog.setTitle(original == null
                ? "Добавление брони"
                : "Редактирование брони");

        dialog.setHeaderText(original == null
                ? "Введите данные новой брони"
                : "Измените данные");

        if (owner != null) {
            dialog.initOwner(owner);
        }

        createForm();
        fillFields();
        configureTypeBox();
        configureButtons();
    }

    private void createForm() {
        typeBox.getItems().addAll("Обычная", "Регулярная");

        startField.setPromptText("10:00");
        endField.setPromptText("11:00");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));

        grid.addRow(0, new Label("Тип:"), typeBox);
        grid.addRow(1, new Label("ID:"), idField);
        grid.addRow(2, new Label("Комната:"), roomField);
        grid.addRow(3, new Label("Сотрудник:"), employeeField);
        grid.addRow(4, new Label("Дата:"), datePicker);
        grid.addRow(5, new Label("Начало:"), startField);
        grid.addRow(6, new Label("Конец:"), endField);

        FlowPane weekdaysPane = new FlowPane(10, 5);
        weekdaysPane.getChildren().addAll(weekdayBoxes);

        grid.add(new Label("Дни недели:"), 0, 7);
        grid.add(weekdaysPane, 1, 7);

        dialog.getDialogPane().setContent(grid);
    }

    private void fillFields() {
        if (original == null) {
            typeBox.setValue("Обычная");
            return;
        }

        idField.setText(String.valueOf(original.getId()));
        roomField.setText(String.valueOf(original.getRoom()));
        employeeField.setText(original.getEmployee());
        datePicker.setValue(original.getDate());

        startField.setText(
                original.getStartTime().format(MeetingRecords.TIME_FORMATTER)
        );

        endField.setText(
                original.getEndTime().format(MeetingRecords.TIME_FORMATTER)
        );

        if (original instanceof RegularBooking regular) {
            typeBox.setValue("Регулярная");

            for (DayOfWeek day : regular.getWeekdays()) {
                getCheckBox(day).setSelected(true);
            }
        } else {
            typeBox.setValue("Обычная");
        }
    }

    private void configureTypeBox() {
        typeBox.setOnAction(event -> {
            boolean isRegular =
                    "Регулярная".equals(typeBox.getValue());

            weekdayBoxes.forEach(box -> {
                box.setDisable(!isRegular);

                if (!isRegular) {
                    box.setSelected(false);
                }
            });
        });

        typeBox.fireEvent(new javafx.event.ActionEvent());
    }

    private void configureButtons() {
        ButtonType saveType = new ButtonType(
                original == null ? "Добавить" : "Сохранить",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveType,
                ButtonType.CANCEL
        );

        Node saveButton =
                dialog.getDialogPane().lookupButton(saveType);

        saveButton.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                event -> {
                    try {
                        MeetingRecords result = createBooking();

                        event.consume();
                        dialog.setResult(result);
                        dialog.close();

                    } catch (NumberFormatException ex) {
                        event.consume();
                        showError(
                                "Ошибка ввода",
                                "ID и номер комнаты должны быть числами"
                        );

                    } catch (DateTimeParseException ex) {
                        event.consume();
                        showError(
                                "Ошибка ввода",
                                "Неверный формат времени. (Например: 09:00)"
                        );

                    } catch (IllegalArgumentException ex) {
                        event.consume();
                        showError(
                                "Некорректные данные",
                                ex.getMessage()
                        );
                    }
                }
        );
    }

    private MeetingRecords createBooking() {
        int id = Integer.parseInt(idField.getText());
        int room = Integer.parseInt(roomField.getText());

        String employee = employeeField.getText();
        var date = datePicker.getValue();

        var start = java.time.LocalTime.parse(
                startField.getText(),
                MeetingRecords.TIME_FORMATTER
        );

        var end = java.time.LocalTime.parse(
                endField.getText(),
                MeetingRecords.TIME_FORMATTER
        );

        MeetingRecords result;

        if ("Регулярная".equals(typeBox.getValue())) {
            List<DayOfWeek> weekdays = new ArrayList<>();

            for (DayOfWeek day : DayOfWeek.values()) {
                if (getCheckBox(day).isSelected()) {
                    weekdays.add(day);
                }
            }

            result = new RegularBooking(
                    id, room, employee, date, start, end, weekdays
            );

        } else {
            result = new Booking(
                    id, room, employee, date, start, end
            );
        }

        boolean idExists = existingBookings.stream()
                .anyMatch(record ->
                        record.getId() == result.getId()
                                && record != original
                );

        if (idExists) {
            throw new IllegalArgumentException(
                    "Запись с таким ID уже существует"
            );
        }

        Editable editable = (Editable) result;
        List<String> errors = editable.validate();

        if (!start.isBefore(end)) {
            errors.add(
                    "Время начала должно быть раньше времени окончания "
            );
        }

        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(
                    String.join("\n", errors)
            );
        }

        return result;
    }

    private CheckBox getCheckBox(DayOfWeek day) {
        return switch (day) {
            case MONDAY -> monday;
            case TUESDAY -> tuesday;
            case WEDNESDAY -> wednesday;
            case THURSDAY -> thursday;
            case FRIDAY -> friday;
            case SATURDAY -> saturday;
            case SUNDAY -> sunday;
        };
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public Optional<MeetingRecords> showAndWait() {
        return dialog.showAndWait();
    }
}
