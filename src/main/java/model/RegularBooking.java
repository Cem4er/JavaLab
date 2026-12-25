
package model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public class RegularBooking extends Booking {
    private DayOfWeek[] weekdays = new DayOfWeek[0];

    @JsonCreator
    public RegularBooking(
            @JsonProperty("id") int id,
            @JsonProperty("room") int room,
            @JsonProperty("employee") String employee,
            @JsonProperty("date") LocalDate date,
            @JsonProperty("startTime") LocalTime startTime,
            @JsonProperty("endTime") LocalTime endTime,
            @JsonProperty("weekdays") DayOfWeek[] weekdays,
            @JsonProperty("purpose") String purpose,
            @JsonProperty("participantsCount") Integer participantsCount
    ) {
        super(id, room, employee, date, startTime, endTime, purpose, participantsCount);
        setWeekdays(weekdays);
    }

    public RegularBooking(
            int id,
            int room,
            String employee,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            DayOfWeek[] weekdays,
            String purpose,
            int participantsCount
    ) {
        this(id, room, employee, date, startTime, endTime, weekdays, purpose, Integer.valueOf(participantsCount));
    }

    public RegularBooking(
            int id,
            int room,
            String employee,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            DayOfWeek[] weekdays,
            String purpose
    ) {
        this(id, room, employee, date, startTime, endTime, weekdays, purpose, 1);
    }

    public RegularBooking(
            int id,
            int room,
            String employee,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            DayOfWeek[] weekdays
    ) {
        this(id, room, employee, date, startTime, endTime, weekdays, "Не указана", 1);
    }

    public DayOfWeek[] getWeekdays() {
        return weekdays.clone();
    }

    public void setWeekdays(DayOfWeek[] weekdays) {
        this.weekdays = weekdays == null ? new DayOfWeek[0] : weekdays.clone();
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

    public String WeekdaysToString() {
        StringBuilder result = new StringBuilder();

        for (DayOfWeek day : weekdays) {
            if (!result.isEmpty()) {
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
        return "id: " + this.getId()
                + ", room: " + this.getRoom()
                + ", employee: " + this.getEmployee()
                + ", date: " + this.getDate()
                + ", start: " + this.getStartTime()
                + ", end: " + this.getEndTime()
                + ", weekdays: " + this.WeekdaysToString()
                + ", purpose: " + this.getPurpose()
                + ", participantsCount: " + this.getParticipantsCount();
    }
}
