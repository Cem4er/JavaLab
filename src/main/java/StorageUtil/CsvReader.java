package StorageUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import StorageUtil.Errors.CsvErrorsCode;
import StorageUtil.Errors.CsvParseException;
import model.Booking;
import model.ErrorBooking;
import model.MeetingRecords;
import model.PastBooking;
import model.RegularBooking;

public class CsvReader {
    public List<MeetingRecords> readFile(String filePath) throws IOException {

        Path path = Path.of(filePath);
        List<MeetingRecords> parsedElements = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(path)) {

            String line;
            boolean isFirstLine = true;
            int lineNumber = 0;
            final int NUMBER_OF_FIELDS = 8;

            while ((line = reader.readLine()) != null) {

                if (isFirstLine) {
                    lineNumber++;
                    isFirstLine = false;
                    continue;
                }

                lineNumber++;
                String[] columns = line.split(",", -1);

                // Объявляем поля заранее, чтобы сохранить то, что успеем прочитать до ошибки
                int id = 0;
                int room = 0;
                String employee = (columns.length > 3 && !columns[3].isBlank()) ? columns[3] : "Неизвестно";
                LocalDate date = null;
                LocalTime start = null;
                LocalTime end = null;

                try {
                    if (columns.length != NUMBER_OF_FIELDS) {
                        throw new CsvParseException(CsvErrorsCode.WRONG_FIELD_COUNT, lineNumber, "Неправильное число полей (" + columns.length + ")");
                    }

                    // Проверка id
                    try {
                        id = Integer.parseInt(columns[1]);
                    } catch (NumberFormatException ex) {
                        throw new CsvParseException(CsvErrorsCode.BAD_NUMBER, lineNumber, "Неверный ID: " + columns[1]);
                    }

                    // Проверка room
                    try {
                        room = Integer.parseInt(columns[2]);
                    } catch (NumberFormatException ex) {
                        throw new CsvParseException(CsvErrorsCode.BAD_NUMBER, lineNumber, "Неверная комната: " + columns[2]);
                    }

                    // Проверка employee
                    if (columns[3] == null || columns[3].isBlank()) {
                        throw new CsvParseException(CsvErrorsCode.EMPTY_REQUIRED_FIELD, lineNumber, "Не заполнено имя сотрудника");
                    }

                    // Проверка date
                    try {
                        date = LocalDate.parse(columns[4], MeetingRecords.DATE_FORMATTER);
                    } catch (DateTimeParseException ex) {
                        throw new CsvParseException(CsvErrorsCode.INVALID_DATE, lineNumber, "Неверный формат даты: " + columns[4]);
                    }

                    // Проверка start
                    try {
                        start = LocalTime.parse(columns[5], MeetingRecords.TIME_FORMATTER);
                    } catch (DateTimeParseException ex) {
                        throw new CsvParseException(CsvErrorsCode.INVALID_TIME, lineNumber, "Неверный формат времени начала: " + columns[5]);
                    }

                    // Проверка end
                    try {
                        end = LocalTime.parse(columns[6], MeetingRecords.TIME_FORMATTER);
                    } catch (DateTimeParseException ex) {
                        throw new CsvParseException(CsvErrorsCode.INVALID_TIME, lineNumber, "Неверный формат времени конца: " + columns[6]);
                    }

                    // Проверка логики (Начало брони раньше конца)
                    if (start.isAfter(end) || start.equals(end)) {
                        throw new CsvParseException(CsvErrorsCode.LOGICAL_ERROR, lineNumber, "Начало позже конца (" + start + " - " + end + ")");
                    }

                    switch (columns[0]) {
                        case "BOOKING" -> parsedElements.add(new Booking(id, room, employee, date, start, end));
                        case "REGULAR" -> {
                            List<DayOfWeek> weekdays;
                            try {
                                weekdays = RegularBooking.StringToWeekdays(columns[7]);
                            } catch (IllegalArgumentException ex) {
                                throw new CsvParseException(CsvErrorsCode.INVALID_WEEKDAYS, lineNumber, "Ошибка в днях недели: " + columns[7]);
                            }
                            parsedElements.add(new RegularBooking(id, room, employee, date, start, end, weekdays));
                        }
                        case "PAST" -> parsedElements.add(new PastBooking(id, room, employee, date, start, end));
                        case "ERROR" -> {
                            String reason = (columns[7] != null && !columns[7].isBlank()) ? columns[7] : "Ошибка в исходных данных";
                            throw new CsvParseException(CsvErrorsCode.LOGICAL_ERROR, lineNumber, reason);
                        }
                        default -> throw new CsvParseException(CsvErrorsCode.UNKNOWN_RECORD_TYPE, lineNumber, "Неизвестный тип: " + columns[0]);
                    }

                } catch (CsvParseException ex) {
                    System.out.println("Ошибка " + ex.getErrorCode() + " в строке " + ex.getLineNumber() + ": " + ex.getMessage());
                    // Добавляем запись в список как ErrorBooking вместо пропуска
                    parsedElements.add(new ErrorBooking(id, room, employee, date, start, end, ex.getMessage()));
                }
            }
            return parsedElements;
        }
    }
}