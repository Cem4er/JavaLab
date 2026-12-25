
package model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;
import java.time.LocalTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PastBooking(
        int id,
        int room,
        String employee,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        String purpose,
        int participantsCount
) implements MeetingRecords {

    public PastBooking {
        purpose = purpose == null || purpose.isBlank() ? "Не указана" : purpose;
        if (participantsCount <= 0) {
            throw new IllegalArgumentException("Количество участников должно быть положительным");
        }
    }

    public PastBooking(
            int id,
            int room,
            String employee,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            String purpose
    ) {
        this(id, room, employee, date, startTime, endTime, purpose, 1);
    }

    public PastBooking(
            int id,
            int room,
            String employee,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime
    ) {
        this(id, room, employee, date, startTime, endTime, "Не указана", 1);
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public int getRoom() {
        return room;
    }

    @Override
    public String getEmployee() {
        return employee;
    }

    @Override
    public String getPurpose() {
        return purpose;
    }

    @Override
    public int getParticipantsCount() {
        return participantsCount;
    }

    @Override
    public LocalDate getDate() {
        return date;
    }

    @Override
    public LocalTime getStartTime() {
        return startTime;
    }

    @Override
    public LocalTime getEndTime() {
        return endTime;
    }

    @Override
    public String ToString() {
        return "id: " + this.id
                + ", room: " + this.room
                + ", employee: " + this.employee
                + ", purpose: " + this.purpose
                + ", participantsCount: " + this.participantsCount
                + ", date: " + this.date
                + ", start: " + this.startTime
                + ", end: " + this.endTime;
    }
}
