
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
import java.util.Arrays;
import java.util.function.BiConsumer;

public class CsvReader {
    private static final int V1_FIELD_COUNT = 8;
    private static final int V2_FIELD_COUNT = 9;
    private static final int V3_FIELD_COUNT = 10;
    private static final int INITIAL_ARRAY_CAPACITY = 10;

    private String[] errors = new String[INITIAL_ARRAY_CAPACITY];
    private int errorCount;

    public String[] getErrors() {
        return Arrays.copyOf(errors, errorCount);
    }

    public int getFileVersion(String filePath) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(
                Path.of(filePath), StandardCharsets.UTF_8
        )) {
            String firstLine = reader.readLine();

            if (firstLine == null || firstLine.isBlank()) {
                throw new IOException("CSV-файл пуст или не содержит заголовок");
            }

            String headerLine = firstLine;
            int version;

            if (firstLine.startsWith("#schema_version=")) {
                String versionValue = firstLine.substring("#schema_version=".length()).trim();

                try {
                    version = Integer.parseInt(versionValue);
                } catch (NumberFormatException exception) {
                    throw new IOException("Некорректная версия CSV-файла: " + versionValue, exception);
                }

                if (version < 1 || version > 3) {
                    throw new IOException("Неподдерживаемая версия CSV-файла: " + version);
                }

                headerLine = reader.readLine();
                if (headerLine == null || headerLine.isBlank()) {
                    throw new IOException("В CSV-файле отсутствует заголовок столбцов");
                }

                validateHeader(headerLine, version);
                return version;
            }

            return detectLegacyVersion(headerLine);
        } catch (CsvParseException exception) {
            throw new IOException("Некорректный заголовок CSV-файла", exception);
        }
    }

    private int detectLegacyVersion(String headerLine) throws IOException, CsvParseException {
        String[] columns = parseCsvLine(headerLine, 1);

        if (columns.length == V1_FIELD_COUNT
                && "weekdays".equalsIgnoreCase(columns[7].trim())) {
            return 1;
        }

        if (columns.length == V2_FIELD_COUNT
                && "purpose".equalsIgnoreCase(columns[8].trim())) {
            return 2;
        }

        if (columns.length == V3_FIELD_COUNT
                && "purpose".equalsIgnoreCase(columns[8].trim())
                && "participantsCount".equalsIgnoreCase(columns[9].trim())) {
            return 3;
        }

        throw new IOException("Неизвестный заголовок CSV-файла");
    }

    private void validateHeader(String headerLine, int version) throws IOException, CsvParseException {
        String[] columns = parseCsvLine(headerLine, 2);
        int expectedCount = version == 1 ? V1_FIELD_COUNT
                : version == 2 ? V2_FIELD_COUNT : V3_FIELD_COUNT;

        if (columns.length != expectedCount) {
            throw new IOException("Заголовок CSV не соответствует указанной версии " + version);
        }

        String[] expectedColumns = version == 1
                ? new String[]{"type", "id", "room", "employee", "data", "start", "end", "weekdays"}
                : version == 2
                ? new String[]{"type", "id", "room", "employee", "data", "start", "end", "weekdays", "purpose"}
                : new String[]{"type", "id", "room", "employee", "data", "start", "end", "weekdays", "purpose", "participantsCount"};

        for (int i = 0; i < expectedColumns.length; i++) {
            if (!expectedColumns[i].equalsIgnoreCase(columns[i].trim())) {
                throw new IOException("Некорректный столбец " + (i + 1)
                        + " в заголовке CSV для версии " + version);
            }
        }
    }

    public MeetingRecords[] readFile(String filePath) throws IOException {
        return readFile(filePath, (processed, total) -> {
        });
    }

    public MeetingRecords[] readFile(
            String filePath,
            BiConsumer<Long, Long> progressListener
    ) throws IOException {
        if (filePath == null || filePath.isBlank()) {
            throw new IllegalArgumentException("Путь к CSV-файлу не задан");
        }

        if (progressListener == null) {
            throw new IllegalArgumentException("Обработчик прогресса не может быть null");
        }

        errorCount = 0;

        Path path = Path.of(filePath);
        int version = getFileVersion(filePath);
        long totalLines;

        try (var lines = Files.lines(path, StandardCharsets.UTF_8)) {
            totalLines = lines.count();
        }

        long progressTotal = Math.max(totalLines, 1);
        MeetingRecords[] parsedElements = new MeetingRecords[INITIAL_ARRAY_CAPACITY];
        int parsedCount = 0;
        long processedLines = 0;

        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            boolean hasVersionHeader;
            try (BufferedReader headerReader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                String firstLine = headerReader.readLine();
                hasVersionHeader = firstLine != null && firstLine.startsWith("#schema_version=");
            }
            int headerLinesToSkip = hasVersionHeader ? 2 : 1;

            while ((line = reader.readLine()) != null) {
                processedLines++;

                if (processedLines <= headerLinesToSkip) {
                    progressListener.accept(processedLines, progressTotal);
                    continue;
                }

                try {
                    MeetingRecords record = parseRecord(
                            parseCsvLine(line, (int) processedLines),
                            version,
                            (int) processedLines
                    );

                    if (parsedCount == parsedElements.length) {
                        parsedElements = expandArray(parsedElements);
                    }

                    parsedElements[parsedCount++] = record;
                } catch (CsvParseException exception) {
                    addError(
                            "Ошибка " + exception.getErrorCode()
                                    + " в строке " + exception.getLineNumber()
                                    + ": " + exception.getMessage()
                    );
                }

                progressListener.accept(processedLines, progressTotal);
            }
        }

        if (processedLines == 0) {
            progressListener.accept(1L, 1L);
        }

        return Arrays.copyOf(parsedElements, parsedCount);
    }

    private MeetingRecords parseRecord(
            String[] columns,
            int version,
            int lineNumber
    ) throws CsvParseException {
        int expectedCount = version == 1
                ? V1_FIELD_COUNT
                : version == 2 ? V2_FIELD_COUNT : V3_FIELD_COUNT;

        if (columns.length != expectedCount) {
            throw new CsvParseException(
                    CsvErrorsCode.WRONG_FIELD_COUNT,
                    lineNumber,
                    "Неправильное число полей (" + columns.length + ")"
            );
        }

        String type = columns[0].trim();
        String purpose = version >= 2 ? columns[8].trim() : "Не указана";
        int participantsCount = version >= 3
                ? parsePositiveNumber(columns[9], lineNumber, "participantsCount")
                : 1;

        int id = parsePositiveNumber(columns[1], lineNumber, "ID");
        int room = parsePositiveNumber(columns[2], lineNumber, "комната");
        String employee = columns[3].trim();

        if (employee.isEmpty()) {
            throw new CsvParseException(
                    CsvErrorsCode.EMPTY_REQUIRED_FIELD,
                    lineNumber,
                    "Не заполнено обязательное поле сотрудника"
            );
        }

        LocalDate date;

        try {
            date = LocalDate.parse(columns[4].trim(), MeetingRecords.DATE_FORMATTER);
        } catch (DateTimeParseException exception) {
            throw new CsvParseException(
                    CsvErrorsCode.INVALID_DATE,
                    lineNumber,
                    "Неправильный формат даты: " + columns[4]
            );
        }

        LocalTime start = parseTime(columns[5], lineNumber);
        LocalTime end = parseTime(columns[6], lineNumber);

        if (!start.isBefore(end)) {
            throw new CsvParseException(
                    CsvErrorsCode.LOGICAL_ERROR,
                    lineNumber,
                    "Начало брони должно быть раньше конца: " + start + " - " + end
            );
        }

        try {
            return switch (type) {
                case "BOOKING" -> new Booking(
                        id, room, employee, date, start, end, purpose, participantsCount
                );
                case "REGULAR" -> {
                    DayOfWeek[] weekdays;

                    try {
                        weekdays = RegularBooking.StringToWeekdays(columns[7].trim());
                    } catch (IllegalArgumentException exception) {
                        throw new CsvParseException(
                                CsvErrorsCode.INVALID_WEEKDAYS,
                                lineNumber,
                                "Ошибка в днях недели: " + columns[7]
                        );
                    }

                    yield new RegularBooking(
                            id,
                            room,
                            employee,
                            date,
                            start,
                            end,
                            weekdays,
                            purpose,
                            participantsCount
                    );
                }
                case "PAST" -> new PastBooking(
                        id, room, employee, date, start, end, purpose, participantsCount
                );
                default -> throw new CsvParseException(
                        CsvErrorsCode.UNKNOWN_RECORD_TYPE,
                        lineNumber,
                        "Неизвестный тип бронирования: " + type
                );
            };
        } catch (CsvParseException exception) {
            throw exception;
        } catch (IllegalArgumentException exception) {
            throw new CsvParseException(
                    CsvErrorsCode.LOGICAL_ERROR,
                    lineNumber,
                    "Некорректные данные бронирования: " + exception.getMessage()
            );
        }
    }

    private String[] parseCsvLine(String line, int lineNumber) throws CsvParseException {
        String[] columns = new String[INITIAL_ARRAY_CAPACITY];
        int columnCount = 0;
        StringBuilder field = new StringBuilder();
        boolean insideQuotes = false;
        boolean quoteClosed = false;

        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);

            if (insideQuotes) {
                if (current == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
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

                columns[columnCount++] = field.toString();
                field.setLength(0);
                quoteClosed = false;
                continue;
            }

            if (current == ',') {
                if (columnCount == columns.length) {
                    columns = expandStringArray(columns);
                }

                columns[columnCount++] = field.toString();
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

        columns[columnCount++] = field.toString();
        return Arrays.copyOf(columns, columnCount);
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
        } catch (NumberFormatException exception) {
            throw new CsvParseException(
                    CsvErrorsCode.BAD_NUMBER,
                    lineNumber,
                    "Неправильное числовое значение в поле " + fieldName + ": " + value
            );
        }

        if (number <= 0) {
            throw new CsvParseException(
                    CsvErrorsCode.LOGICAL_ERROR,
                    lineNumber,
                    "Поле " + fieldName + " должно быть положительным: " + number
            );
        }

        return number;
    }

    private LocalTime parseTime(String value, int lineNumber) throws CsvParseException {
        try {
            return LocalTime.parse(value.trim(), MeetingRecords.TIME_FORMATTER);
        } catch (DateTimeParseException exception) {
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

        errors[errorCount++] = error;
    }

    private MeetingRecords[] expandArray(MeetingRecords[] array) {
        MeetingRecords[] newArray = new MeetingRecords[array.length * 2];
        System.arraycopy(array, 0, newArray, 0, array.length);
        return newArray;
    }

    private String[] expandStringArray(String[] array) {
        String[] newArray = new String[array.length * 2];
        System.arraycopy(array, 0, newArray, 0, array.length);
        return newArray;
    }
}
