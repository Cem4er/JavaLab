import model.*;

import StorageUtil.CsvReader;
import StorageUtil.CsvWriter;
import model.MeetingRecords;

import java.io.IOException;
import java.util.List;
import java.util.ArrayList;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DayOfWeek;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

public static void main(String[] args) {
    System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));

    String path = "C:\\Users\\klimf\\IdeaProjects\\RoomReservation\\src\\main\\java\\data.csv";

    LocalTime start = LocalTime.of(20, 10);
    LocalTime end = LocalTime.of(22, 12);
    LocalDate date = LocalDate.of(2008, 12, 8);
    List<DayOfWeek> weekdays = new ArrayList<>(List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.FRIDAY));

    Booking bk1 = new Booking(1, 2, "Ivan Ivanovich", date, start, end);
    RegularBooking rbk = new RegularBooking(33, 33333, "333333", date, start, end, weekdays);
    PastBooking pbk = new PastBooking(233, 445, "fsd", date, start, end);


    /* System.out.println(bk1.ToString());

    System.out.println(rbk.ToString());

    System.out.println(pbk.ToString());

    System.out.println("--------------------");
    LocalTime start1 = LocalTime.of(1, 0);
    LocalTime end1 = LocalTime.of(2, 3);
    LocalDate date1 = LocalDate.of(1890, 2, 22);
    List<DayOfWeek> weekdays1 = new ArrayList<>(List.of(DayOfWeek.SUNDAY, DayOfWeek.TUESDAY, DayOfWeek.SATURDAY));

    bk1.setDate(date1);
    bk1.setEmployee("ANANAS");
    bk1.setStart(start1);
    bk1.setEnd(end1);

    rbk.setWeekdays(weekdays1);
    System.out.println(bk1.ToString());
    System.out.println(rbk.ToString()); */

    CsvReader reader = new CsvReader();
    CsvWriter writer = new CsvWriter();

    List<MeetingRecords> example = new ArrayList<>(List.of(bk1, rbk, pbk));

    try {
        List<MeetingRecords> records = reader.readFile(path);
        System.out.println("Файл прочитан.");
        for (MeetingRecords record : records){
            System.out.println(record);
        }
        writer.writeFile(path, example);
    } catch (IOException e){
        System.out.println("Ошибка при чтении файла.");
    }


}

//type,id,room,employee,data,start,end,weekdays
//BOOKING,1,123,Ivan,13.10.2026,10:00,11:00,
//REGULAR,2,321,Anna,11.12.2026,12:00,13:00,MONDAY|WEDNESDAY
//PAST,3,222,Petya,10.10.2026,14:00,10:00,