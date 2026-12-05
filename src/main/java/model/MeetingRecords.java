
package model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "recordType")
@JsonSubTypes({
        @JsonSubTypes.Type(value = Booking.class, name = "booking"),
        @JsonSubTypes.Type(value = RegularBooking.class, name = "regularBooking"),
        @JsonSubTypes.Type(value = PastBooking.class, name = "pastBooking")
})
public interface MeetingRecords {
    int getId();

    int getRoom();

    String getEmployee();

    String getPurpose();

    int getParticipantsCount();

    LocalDate getDate();

    LocalTime getStartTime();

    LocalTime getEndTime();

    DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    String ToString();
}
