package StorageUtil;

import model.*;

import java.nio.file.StandardOpenOption;
import java.util.List;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class CsvWriter {
    public void writeFile(String filePath, List<MeetingRecords> objects) throws IOException {

        Path path = Path.of(filePath);

         try (BufferedWriter writer = Files.newBufferedWriter(path,StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {

             writer.write("type,id,room,employee,data,start,end,weekdays");
             writer.newLine();

             for(MeetingRecords record : objects){

                 if (record instanceof RegularBooking){

                     writer.write("REGULAR,"
                             + record.getId() + ","
                             + record.getRoom() + ","
                             + record.getEmployee() + ","
                             + record.getDate().format(MeetingRecords.DATE_FORMATTER) + ","
                             + record.getStartTime().format(MeetingRecords.TIME_FORMATTER) + ","
                             + record.getEndTime().format(MeetingRecords.TIME_FORMATTER) + ","
                             + ((RegularBooking) record).WeekdaysToString());
                     writer.newLine();
                 }


                 else if (record instanceof Booking) {

                     writer.write("BOOKING,"
                             + record.getId() + ","
                             + record.getRoom() + ","
                             + record.getEmployee() + ","
                             + record.getDate().format(MeetingRecords.DATE_FORMATTER) + ","
                             + record.getStartTime().format(MeetingRecords.TIME_FORMATTER) + ","
                             + record.getEndTime().format(MeetingRecords.TIME_FORMATTER) + ",");
                     writer.newLine();
                 }


                 else if (record instanceof PastBooking) {

                     writer.write("PAST,"
                             + record.getId() + ","
                             + record.getRoom() + ","
                             + record.getEmployee() + ","
                             + record.getDate().format(MeetingRecords.DATE_FORMATTER) + ","
                             + record.getStartTime().format(MeetingRecords.TIME_FORMATTER) + ","
                             + record.getEndTime().format(MeetingRecords.TIME_FORMATTER) + ",");
                     writer.newLine();
                 }
             }
         }
    }
}
