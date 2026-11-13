package model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public interface MeetingRecords {
    int getId();
    int getRoom();
    String getEmployee();
    LocalDate getDate();
    LocalTime getStartTime();
    LocalTime getEndTime();

    static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    String ToString();
}
