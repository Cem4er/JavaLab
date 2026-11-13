package StorageUtil;

import StorageUtil.Errors.CsvErrorsCode;
import StorageUtil.Errors.CsvParseException;
import model.*;

import java.time.DayOfWeek;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.ArrayList;
import java.time.LocalDate;
import java.time.LocalTime;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class CsvReader {

    final List<String> errors = new ArrayList<>();

    public List<String> getErrors() {
        return errors;
    }

    public List<MeetingRecords> readFile(String filePath) throws IOException {

        errors.clear();

        Path path = Path.of(filePath);
        List<MeetingRecords> parsedElements = new ArrayList<>();


        try (BufferedReader reader = Files.newBufferedReader(path)){

            String line;
            boolean isFirstLine = true;
            int lineNumber = 0;
            int skippedLines = 0;
            final int NUMBER_OF_FIELDS = 8;

            while ((line = reader.readLine()) != null) {

                if(isFirstLine){
                    lineNumber++;
                    isFirstLine = false;
                    continue;
                }

                else{

                    try {

                        String[] columns = line.split(",", -1);
                        lineNumber++;

                        if (columns.length == NUMBER_OF_FIELDS){

                            //Проверка id
                            int id = 0;
                            try {
                                id = Integer.parseInt(columns[1]);
                            }
                            catch (NumberFormatException ex){
                                throw new CsvParseException(CsvErrorsCode.BAD_NUMBER, lineNumber, "Неправильный тип данных в колонке: " + columns[1]);
                            }


                            //Проверка room
                            int room = 0;
                            try {
                                room = Integer.parseInt(columns[2]);
                            }
                            catch (NumberFormatException ex){
                                throw new CsvParseException(CsvErrorsCode.BAD_NUMBER, lineNumber, "Неправильный тип данных в колонке: " + columns[2]);
                            }


                            //Проверка employee
                            String employee = null;
                            if (columns[3] == null || columns[3].isBlank()){
                                throw new CsvParseException(CsvErrorsCode.EMPTY_REQUIRED_FIELD, lineNumber, "Не полнено обязательное поле");
                            }
                            else{
                                employee = columns[3];
                            }


                            //Проверка date
                            LocalDate date = null;
                            try {
                                date = LocalDate.parse(columns[4], MeetingRecords.DATE_FORMATTER);
                            }
                            catch (DateTimeParseException ex){
                                throw new CsvParseException(CsvErrorsCode.INVALID_DATE, lineNumber, "Неправильный формат даты: " + columns[4]);
                            }


                            //Проверка start
                            LocalTime start = null;
                            try {
                                start = LocalTime.parse(columns[5], MeetingRecords.TIME_FORMATTER);
                            }
                            catch (DateTimeParseException ex){
                                throw new CsvParseException(CsvErrorsCode.INVALID_TIME, lineNumber, "Неправильный формат времени: " + columns[5]);
                            }


                            //Проверка end
                            LocalTime end = null;
                            try {
                                end = LocalTime.parse(columns[6], MeetingRecords.TIME_FORMATTER);
                            }
                            catch (DateTimeParseException ex){
                                throw new CsvParseException(CsvErrorsCode.INVALID_TIME, lineNumber, "Неправильный формат времени: " + columns[6]);
                            }


                            //Проверка логики (Начало брони раньше конца)
                            if (start.isAfter(end) || start.equals(end)){
                                throw new CsvParseException(CsvErrorsCode.LOGICAL_ERROR, lineNumber, "Ошибка логики (Начало брони раньше конца): " + start + " - " + end);
                            }


                            switch (columns[0]){

                                case "BOOKING":
                                    Booking bk = new Booking(id, room, employee, date, start, end);
                                    parsedElements.add(bk);
                                    break;

                                case "REGULAR":
                                    List<DayOfWeek> weekdays = new ArrayList<>();
                                    try {
                                        weekdays = RegularBooking.StringToWeekdays(columns[7]);
                                    }
                                    catch (IllegalArgumentException ex){
                                        throw new CsvParseException(CsvErrorsCode.INVALID_WEEKDAYS, lineNumber, "Ошибка в днях недели: " + columns[7]);
                                    }
                                    RegularBooking rb = new RegularBooking(id, room, employee, date, start, end, weekdays);
                                    parsedElements.add(rb);
                                    break;

                                case "PAST":
                                    PastBooking pb = new PastBooking(id, room, employee, date, start, end);
                                    parsedElements.add(pb);
                                    break;

                                default:
                                    throw new CsvParseException(CsvErrorsCode.UNKNOWN_RECORD_TYPE, lineNumber, "Неизвестный тип бронирования: " + columns[0]);

                            }
                        }

                        else {
                            throw new CsvParseException(CsvErrorsCode.WRONG_FIELD_COUNT, lineNumber, "Неправильное число полей (" + columns.length + ")");
                        }
                    }
                    catch (CsvParseException ex){
                        errors.add(
                                "Ошибка " + ex.getErrorCode()
                                        + " в строке " + ex.getLineNumber()
                                        + ": " + ex.getMessage()
                        );

                        skippedLines++;
                        continue;
                    }
                }
            }
            return parsedElements;
        }
    }
}
