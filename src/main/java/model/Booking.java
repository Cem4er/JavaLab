package model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.time.LocalTime;

public class Booking implements Editable, MeetingRecords {
    private int id;
    private int room;
    private String employee;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;


    @JsonCreator
    public Booking(
            @JsonProperty("id") int id,
            @JsonProperty("room") int room,
            @JsonProperty("employee") String employee,
            @JsonProperty("date") LocalDate date,
            @JsonProperty("startTime") LocalTime startTime,
            @JsonProperty("endTime") LocalTime endTime) {
        this.id = id;
        this.room = room;
        this.employee = employee;
        this.date = date;
        this.startTime = startTime;
        this.endTime = endTime;
    }



    public int getId(){
        return id;
    }

    public int getRoom(){
        return room;
    }

    public String getEmployee(){
        return employee;
    }

    public LocalDate getDate(){
        return date;
    }

    public LocalTime getStartTime(){
        return startTime;
    }

    public LocalTime getEndTime(){
        return endTime;
    }



    public void setId(int id){
        this.id = id;
    }

    public void setRoom(int room){
        this.room = room;
    }

    public void setEmployee(String employee){
        this.employee = employee;
    }

    public void setDate(LocalDate date){
        this.date = date;
    }

    public void setStart(LocalTime startTime){
        this.startTime = startTime;
    }

    public void setEnd(LocalTime endTime){
        this.endTime = endTime;
    }


    @Override
    public String[] validate() {
        String[] errors = new String[6];
        int count = 0;

        if(id < 0){
            errors[count++] = "Неверный ID";
        }
        if (room <= 0) {
            errors[count++] = "Неверный номер комнаты";
        }
        if (employee == null || employee.isBlank()) {
            errors[count++] = "Имя сотрудника не указано";
        }
        if (date == null){
            errors[count++] = "Дата не указана";
        }
        if (startTime == null){
            errors[count++] = "Время начала не указано";
        }
        if (endTime == null){
            errors[count++] = "Время конца не указано";
        }

        String[] result = new String[count];

        System.arraycopy(errors, 0, result, 0, count);

        return result;
    }

    @Override
    public String ToString() {
        return "id: " + this.id + ", room: " + this.room + ", employee: " + this.employee + ", date: " + this.date + ", start: " + this.startTime + ", end: " + this.endTime;
    }
}
