package model;

import java.time.LocalDate;
import java.time.LocalTime;

public record PastBooking(int id, int room, String employee, LocalDate date, LocalTime startTime, LocalTime endTime) implements MeetingRecords{

    public PastBooking(int id, int room, String employee, LocalDate date, LocalTime startTime, LocalTime endTime){
            this.id = id;
            this.room = room;
            this.employee = employee;
            this.date = date;
            this.startTime = startTime;
            this.endTime = endTime;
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
        return "id: " + this.id + ", room: " + this.room + ", employee: " + this.employee + ", date: " + this.date + ", start: " + this.startTime + ", end: " + this.endTime;
    }
}
