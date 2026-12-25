package controller;

import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;

import model.*;

import java.time.DayOfWeek;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.function.Predicate;

public class BookingDialog {

    private final Dialog<MeetingRecords> dialog = new Dialog<>();

    private final ComboBox<String> typeBox = new ComboBox<>();

    private final TextField idField = new TextField();
    private final TextField roomField = new TextField();
    private final TextField employeeField = new TextField();
    private final TextField purposeField = new TextField();
    private final TextField participantsCountField = new TextField("1");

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

    private final CheckBox[] weekdayBoxes = {
            monday, tuesday, wednesday, thursday,
            friday, saturday, sunday
    };

    private final MeetingRecords original;
    private final ObservableList<MeetingRecords> existingBookings;
    private final Predicate<MeetingRecords> conflictValidator;

    public BookingDialog(
            Window owner,
            MeetingRecords original,
            ObservableList<MeetingRecords> existingBookings,
            Predicate<MeetingRecords> conflictValidator
    ) {
        this.original = original;
        this.existingBookings = existingBookings;
        this.conflictValidator = conflictValidator;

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
        grid.addRow(4, new Label("Цель бронирования:"), purposeField);
        grid.addRow(5, new Label("Число посетителей:"), participantsCountField);
        grid.addRow(6, new Label("Дата:"), datePicker);
        grid.addRow(7, new Label("Начало:"), startField);
        grid.addRow(8, new Label("Конец:"), endField);

        FlowPane weekdaysPane = new FlowPane(10, 5);
        weekdaysPane.getChildren().addAll(weekdayBoxes);

        grid.add(new Label("Дни недели:"), 0, 9);
        grid.add(weekdaysPane, 1, 9);

        dialog.getDialogPane().setContent(grid);
    }

    private void fillFields() {
        if (original == null) {
            typeBox.setValue("Обычная");
            return;
        }

        idField.setText(String.valueOf(original.getId()));
        idField.setEditable(false);
        idField.setFocusTraversable(false);
        roomField.setText(String.valueOf(original.getRoom()));
        employeeField.setText(original.getEmployee());
        purposeField.setText(original.getPurpose());
        participantsCountField.setText(String.valueOf(original.getParticipantsCount()));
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

            for (CheckBox box : weekdayBoxes) {
                box.setDisable(!isRegular);

                if (!isRegular) {
                    box.setSelected(false);
                }
            }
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
                                "ID, номер комнаты и число посетителей должны быть целыми числами"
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
        String purpose = purposeField.getText();
        int participantsCount = Integer.parseInt(participantsCountField.getText().trim());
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
            DayOfWeek[] weekdays = new DayOfWeek[weekdayBoxes.length];
            int count = 0;

            for (DayOfWeek day : DayOfWeek.values()) {
                if (getCheckBox(day).isSelected()) {
                    weekdays[count] = day;
                    count++;
                }
            }

            DayOfWeek[] exactWeekdays = new DayOfWeek[count];

            for (int i = 0; i < count; i++) {
                exactWeekdays[i] = weekdays[i];
            }

            result = new RegularBooking(
                    id, room, employee, date, start, end, exactWeekdays,
                    purpose, participantsCount
            );

        } else {
            result = new Booking(
                    id, room, employee, date, start, end,
                    purpose, participantsCount
            );
        }

        boolean idExists = false;

        for (MeetingRecords record : existingBookings) {
            if (record.getId() == result.getId() && record != original) {
                idExists = true;
                break;
            }
        }

        if (idExists) {
            throw new IllegalArgumentException(
                    "Запись с таким ID уже существует"
            );
        }

        Editable editable = (Editable) result;
        String[] errors = editable.validate();

        boolean invalidTime = !start.isBefore(end);

        if (invalidTime || errors.length > 0) {
            StringBuilder errorMessage = new StringBuilder();

            for (String error : errors) {
                if (!errorMessage.isEmpty()) {
                    errorMessage.append("\n");
                }

                errorMessage.append(error);
            }

            if (invalidTime) {
                if (!errorMessage.isEmpty()) {
                    errorMessage.append("\n");
                }

                errorMessage.append(
                        "Время начала должно быть раньше времени окончания"
                );
            }

            throw new IllegalArgumentException(errorMessage.toString());
        }

        if (conflictValidator.test(result)) {
            throw new IllegalArgumentException(
                    "В комнате №" + result.getRoom()
                            + " уже существует бронь на выбранное время.\n"
                            + "Выберите другую комнату или время."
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
