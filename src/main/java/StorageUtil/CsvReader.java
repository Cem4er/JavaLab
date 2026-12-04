package StorageUtil;

import StorageUtil.Errors.CsvErrorsCode;
import StorageUtil.Errors.CsvParseException;
import model.Booking;
import model.MeetingRecords;
import model.PastBooking;
import model.RegularBooking;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.function.BiConsumer;

public class CsvReader {

    private static final int NUMBER_OF_FIELDS = 8;
    private static final int INITIAL_ARRAY_CAPACITY = 10;

    private String[] errors = new String[INITIAL_ARRAY_CAPACITY];
    private int errorCount = 0;

    public String[] getErrors() {
        String[] result = new String[errorCount];
        System.arraycopy(errors, 0, result, 0, errorCount);
        return result;
    }

    public MeetingRecords[] readFile(String filePath) throws IOException {
        return readFile(filePath, (processed, total) -> { });
    }

    public MeetingRecords[] readFile(
            String filePath,
            BiConsumer<Long, Long> progressListener
    ) throws IOException {

        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("Путь к CSV-файлу не задан");
        }

        if (progressListener == null) {
            throw new IllegalArgumentException(
                    "Обработчик прогресса не может быть null"
            );
        }

        errorCount = 0;

        Path path = Path.of(filePath);
        long totalLines;

        try (var lines = Files.lines(path, StandardCharsets.UTF_8)) {
            totalLines = lines.count();
        }

        long progressTotal = Math.max(totalLines, 1);

        MeetingRecords[] parsedElements =
                new MeetingRecords[INITIAL_ARRAY_CAPACITY];

        int parsedCount = 0;
        long processedLines = 0;
        boolean isFirstLine = true;

        try (BufferedReader reader =
                     Files.newBufferedReader(path, StandardCharsets.UTF_8)) {

            String line;

            while ((line = reader.readLine()) != null) {
                processedLines++;

                if (isFirstLine) {
                    isFirstLine = false;
                    progressListener.accept(processedLines, progressTotal);
                    continue;
                }

                try {
                    String[] columns =
                            parseCsvLine(line, (int) processedLines);

                    if (columns.length != NUMBER_OF_FIELDS) {
                        throw new CsvParseException(
                                CsvErrorsCode.WRONG_FIELD_COUNT,
                                (int) processedLines,
                                "Неправильное число полей (" +
                                        columns.length + ")"
                        );
                    }

                    String type = columns[0].trim();

                    int id = parsePositiveNumber(
                            columns[1],
                            (int) processedLines,
                            "ID"
                    );

                    int room = parsePositiveNumber(
                            columns[2],
                            (int) processedLines,
                            "комната"
                    );

                    String employee = columns[3].trim();

                    if (employee.isEmpty()) {
                        throw new CsvParseException(
                                CsvErrorsCode.EMPTY_REQUIRED_FIELD,
                                (int) processedLines,
                                "Не заполнено обязательное поле сотрудника"
                        );
                    }

                    LocalDate date;

                    try {
                        date = LocalDate.parse(
                                columns[4].trim(),
                                MeetingRecords.DATE_FORMATTER
                        );
                    } catch (DateTimeParseException ex) {
                        throw new CsvParseException(
                                CsvErrorsCode.INVALID_DATE,
                                (int) processedLines,
                                "Неправильный формат даты: " + columns[4]
                        );
                    }

                    LocalTime start = parseTime(
                            columns[5],
                            (int) processedLines
                    );

                    LocalTime end = parseTime(
                            columns[6],
                            (int) processedLines
                    );

                    if (!start.isBefore(end)) {
                        throw new CsvParseException(
                                CsvErrorsCode.LOGICAL_ERROR,
                                (int) processedLines,
                                "Начало брони должно быть раньше конца: " +
                                        start + " - " + end
                        );
                    }

                    MeetingRecords record;

                    try {
                        switch (type) {
                            case "BOOKING" -> record = new Booking(
                                    id, room, employee, date, start, end
                            );

                            case "REGULAR" -> {
                                DayOfWeek[] weekdays;

                                try {
                                    weekdays =
                                            RegularBooking.StringToWeekdays(
                                                    columns[7].trim()
                                            );
                                } catch (IllegalArgumentException ex) {
                                    throw new CsvParseException(
                                            CsvErrorsCode.INVALID_WEEKDAYS,
                                            (int) processedLines,
                                            "Ошибка в днях недели: " +
                                                    columns[7]
                                    );
                                }

                                record = new RegularBooking(
                                        id,
                                        room,
                                        employee,
                                        date,
                                        start,
                                        end,
                                        weekdays
                                );
                            }

                            case "PAST" -> record = new PastBooking(
                                    id, room, employee, date, start, end
                            );

                            default -> throw new CsvParseException(
                                    CsvErrorsCode.UNKNOWN_RECORD_TYPE,
                                    (int) processedLines,
                                    "Неизвестный тип бронирования: " + type
                            );
                        }

                    } catch (CsvParseException ex) {
                        throw ex;

                    } catch (IllegalArgumentException ex) {
                        throw new CsvParseException(
                                CsvErrorsCode.LOGICAL_ERROR,
                                (int) processedLines,
                                "Некорректные данные бронирования: " +
                                        ex.getMessage()
                        );
                    }

                    if (parsedCount == parsedElements.length) {
                        parsedElements = expandArray(parsedElements);
                    }

                    parsedElements[parsedCount] = record;
                    parsedCount++;

                } catch (CsvParseException ex) {
                    addError(
                            "Ошибка " + ex.getErrorCode()
                                    + " в строке " + ex.getLineNumber()
                                    + ": " + ex.getMessage()
                    );
                }

                progressListener.accept(processedLines, progressTotal);
            }
        }

        if (processedLines == 0) {
            progressListener.accept(1L, 1L);
        }

        MeetingRecords[] result =
                new MeetingRecords[parsedCount];

        System.arraycopy(
                parsedElements,
                0,
                result,
                0,
                parsedCount
        );

        return result;
    }

    private String[] parseCsvLine(
            String line,
            int lineNumber
    ) throws CsvParseException {

        String[] columns = new String[INITIAL_ARRAY_CAPACITY];
        int columnCount = 0;

        StringBuilder field = new StringBuilder();

        boolean insideQuotes = false;
        boolean quoteClosed = false;

        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);

            if (insideQuotes) {
                if (current == '"') {
                    if (i + 1 < line.length()
                            && line.charAt(i + 1) == '"') {

                        field.append('"');
                        i++;

                    } else {
                        insideQuotes = false;
                        quoteClosed = true;
                    }

                } else {
                    field.append(current);
                }

                continue;
            }

            if (quoteClosed) {
                if (current != ',') {
                    throw malformedCsvLine(lineNumber);
                }

                if (columnCount == columns.length) {
                    columns = expandStringArray(columns);
                }

                columns[columnCount] = field.toString();
                columnCount++;

                field.setLength(0);
                quoteClosed = false;

                continue;
            }

            if (current == ',') {
                if (columnCount == columns.length) {
                    columns = expandStringArray(columns);
                }

                columns[columnCount] = field.toString();
                columnCount++;

                field.setLength(0);

            } else if (current == '"') {
                if (field.length() != 0) {
                    throw malformedCsvLine(lineNumber);
                }

                insideQuotes = true;

            } else {
                field.append(current);
            }
        }

        if (insideQuotes) {
            throw malformedCsvLine(lineNumber);
        }

        if (columnCount == columns.length) {
            columns = expandStringArray(columns);
        }

        columns[columnCount] = field.toString();
        columnCount++;

        String[] result = new String[columnCount];

        System.arraycopy(
                columns,
                0,
                result,
                0,
                columnCount
        );

        return result;
    }

    private CsvParseException malformedCsvLine(int lineNumber) {
        return new CsvParseException(
                CsvErrorsCode.WRONG_FIELD_COUNT,
                lineNumber,
                "Некорректное форматирование кавычек в CSV-строке"
        );
    }

    private int parsePositiveNumber(
            String value,
            int lineNumber,
            String fieldName
    ) throws CsvParseException {

        final int number;

        try {
            number = Integer.parseInt(value.trim());

        } catch (NumberFormatException ex) {
            throw new CsvParseException(
                    CsvErrorsCode.BAD_NUMBER,
                    lineNumber,
                    "Неправильное числовое значение в поле " +
                            fieldName + ": " + value
            );
        }

        if (number <= 0) {
            throw new CsvParseException(
                    CsvErrorsCode.LOGICAL_ERROR,
                    lineNumber,
                    "Поле " + fieldName +
                            " должно быть положительным: " + number
            );
        }

        return number;
    }

    private LocalTime parseTime(
            String value,
            int lineNumber
    ) throws CsvParseException {

        try {
            return LocalTime.parse(
                    value.trim(),
                    MeetingRecords.TIME_FORMATTER
            );

        } catch (DateTimeParseException ex) {
            throw new CsvParseException(
                    CsvErrorsCode.INVALID_TIME,
                    lineNumber,
                    "Неправильный формат времени: " + value
            );
        }
    }

    private void addError(String error) {
        if (errorCount == errors.length) {
            errors = expandStringArray(errors);
        }

        errors[errorCount] = error;
        errorCount++;
    }

    private MeetingRecords[] expandArray(MeetingRecords[] array) {
        MeetingRecords[] newArray =
                new MeetingRecords[array.length * 2];

        System.arraycopy(
                array,
                0,
                newArray,
                0,
                array.length
        );

        return newArray;
    }

    private String[] expandStringArray(String[] array) {
        String[] newArray = new String[array.length * 2];

        System.arraycopy(
                array,
                0,
                newArray,
                0,
                array.length
        );

        return newArray;
    }
}
