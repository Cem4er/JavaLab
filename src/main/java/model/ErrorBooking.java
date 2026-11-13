package model;

import java.time.LocalDate;
import java.time.LocalTime;

public record ErrorBooking(
        int id,
        int room,
        String employee,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        String errorMessage
) implements MeetingRecords {

    @Override
    public int getId() { return id; }

    @Override
    public int getRoom() { return room; }

    @Override
    public String getEmployee() { return employee; }

    @Override
    public LocalDate getDate() { return date; }

    @Override
    public LocalTime getStartTime() { return startTime; }

    @Override
    public LocalTime getEndTime() { return endTime; }

    @Override
    public String ToString() {
        return "ERROR [id: " + id + ", room: " + room + ", employee: " + employee + ", error: " + errorMessage + "]";
    }
}