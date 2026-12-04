package model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DayOfWeek;

public class RegularBooking extends Booking{
    private DayOfWeek[] weekdays = new DayOfWeek[0];

    @JsonCreator
    public RegularBooking(
            @JsonProperty("id") int id,
            @JsonProperty("room") int room,
            @JsonProperty("employee") String employee,
            @JsonProperty("date") LocalDate date,
            @JsonProperty("startTime") LocalTime startTime,
            @JsonProperty("endTime") LocalTime endTime,
            @JsonProperty("weekdays") DayOfWeek[] weekdays) {
        super(id, room, employee, date, startTime, endTime);
        setWeekdays(weekdays);
    }


    public DayOfWeek[] getWeekdays(){
        return weekdays.clone();
    }


    public void setWeekdays(DayOfWeek[] weekdays) {
        if (weekdays == null){
            this.weekdays = new DayOfWeek[0];
        }
        else{
            this.weekdays = weekdays.clone();
        }

    }



    @Override
    public String[] validate() {

        String[] baseErrors = super.validate();

        int additionalErrors = weekdays.length == 0 ? 1 : 0;

        String[] errors = new String[baseErrors.length + additionalErrors];

        System.arraycopy(baseErrors, 0, errors, 0, baseErrors.length);

        if (additionalErrors > 0) {
            errors[baseErrors.length] = "Отсутствуют дни регулярной брони";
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

    public static DayOfWeek[] StringToWeekdays(String stringDays) {

        if (stringDays == null || stringDays.isBlank()) {
            return new DayOfWeek[0];
        }

        String[] days = stringDays.split("\\|");
        DayOfWeek[] result = new DayOfWeek[days.length];

        for (int i = 0; i < days.length; i++) {
            result[i] = DayOfWeek.valueOf(days[i].trim());
        }

        return result;
    }

    @Override
    public String ToString() {
        return "id: " + this.getId() + ", room: " + this.getRoom() + ", employee: " + this.getEmployee() + ", date: " + this.getDate() + ", start: " + this.getStartTime() + ", end: " + this.getEndTime() + ", weekdays: " + this.WeekdaysToString();
    }
}
