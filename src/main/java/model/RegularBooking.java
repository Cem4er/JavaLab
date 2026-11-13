package model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.List;
import java.util.ArrayList;

public class RegularBooking extends Booking{
    private List<DayOfWeek> weekdays = new ArrayList<>();

    public RegularBooking(int id, int room, String employee, LocalDate date, LocalTime startTime, LocalTime endTime, List<DayOfWeek> weekdays){
        super(id, room, employee, date, startTime, endTime);
        this.weekdays = weekdays;
    }



    public List<DayOfWeek> getWeekdays(){
        return weekdays;
    }




    public void setWeekdays(List<DayOfWeek> weekdays){
        this.weekdays = weekdays;
    }



    @Override
    public List<String> validate() {
        List<String> errors = super.validate();

        if(weekdays.isEmpty()){
            errors.add("Отсутствуют дни регулярной брони");
        }

        return errors;
    }

    public String WeekdaysToString(){
        StringBuilder result = new StringBuilder();

        for (DayOfWeek day : weekdays){

            if(!result.isEmpty()){
                result.append("|");
            }

            result.append(day);
        }

        return result.toString();
    }

    public static List<DayOfWeek> StringToWeekdays(String stringDays){
        List<DayOfWeek> result = new ArrayList<>();
        String[] weekdays = stringDays.split("\\|");

        for (String day : weekdays){
            result.add(DayOfWeek.valueOf(day));
        }

        return result;
    }

    @Override
    public String ToString() {
        return "id: " + this.getId() + ", room: " + this.getRoom() + ", employee: " + this.getEmployee() + ", date: " + this.getDate() + ", start: " + this.getStartTime() + ", end: " + this.getEndTime() + ", weekdays: " + this.WeekdaysToString();
    }
}
