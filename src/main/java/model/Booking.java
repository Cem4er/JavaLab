package model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class Booking implements Editable, MeetingRecords {
    private int id;
    private int room;
    private String employee;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;


    public Booking(int id, int room, String employee, LocalDate date, LocalTime startTime, LocalTime endTime){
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
    public List<String> validate() {
        List<String> errors = new ArrayList<>();

        if(id < 0){
            errors.add("Неверный ID");
        }
        if (room <= 0) {
            errors.add("Неверный номер комнаты");
        }
        if (employee == null || employee.isBlank()) {
            errors.add("Имя сотрудника не указано");
        }
        if (date == null){
            errors.add("Дата не указана");
        }
        if (startTime == null){
            errors.add("Время начала не указано");
        }
        if (endTime == null){
            errors.add("Время конца не указано");
        }

        return errors;
    }

    @Override
    public String ToString() {
        return "id: " + this.id + ", room: " + this.room + ", employee: " + this.employee + ", date: " + this.date + ", start: " + this.startTime + ", end: " + this.endTime;
    }
}
