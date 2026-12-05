
package StorageUtil;

import model.Booking;
import model.MeetingRecords;
import model.PastBooking;
import model.RegularBooking;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class CsvWriter {
    public void writeFile(String filePath, MeetingRecords[] objects) throws IOException {
        writeFile(filePath, objects, 3);
    }

    public void writeFile(String filePath, MeetingRecords[] objects, int version) throws IOException {
        if (objects == null) {
            throw new IllegalArgumentException("Массив записей не может быть null");
        }

        if (version < 1 || version > 3) {
            throw new IOException("Неподдерживаемая версия CSV-формата: " + version);
        }

        Path path = Path.of(filePath);

        try (BufferedWriter writer = Files.newBufferedWriter(
                path,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        )) {
            writer.write("#schema_version=" + version);
            writer.newLine();

            if (version == 1) {
                writer.write("type,id,room,employee,data,start,end,weekdays");
            } else if (version == 2) {
                writer.write("type,id,room,employee,data,start,end,weekdays,purpose");
            } else {
                writer.write("type,id,room,employee,data,start,end,weekdays,purpose,participantsCount");
            }

            writer.newLine();

            for (MeetingRecords record : objects) {
                if (record == null) {
                    throw new IOException("Массив содержит null вместо записи");
                }

                String type;
                String weekdays = "";

                if (record instanceof RegularBooking regular) {
                    type = "REGULAR";
                    weekdays = regular.WeekdaysToString();
                } else if (record instanceof Booking) {
                    type = "BOOKING";
                } else if (record instanceof PastBooking) {
                    type = "PAST";
                } else {
                    throw new IOException("Неизвестный тип записи: " + record.getClass().getName());
                }

                StringBuilder line = new StringBuilder();

                line.append(type).append(',')
                        .append(record.getId()).append(',')
                        .append(record.getRoom()).append(',')
                        .append(escapeCsv(record.getEmployee())).append(',')
                        .append(record.getDate().format(MeetingRecords.DATE_FORMATTER)).append(',')
                        .append(record.getStartTime().format(MeetingRecords.TIME_FORMATTER)).append(',')
                        .append(record.getEndTime().format(MeetingRecords.TIME_FORMATTER)).append(',')
                        .append(escapeCsv(weekdays));

                if (version >= 2) {
                    line.append(',').append(escapeCsv(record.getPurpose()));
                }

                if (version >= 3) {
                    line.append(',').append(record.getParticipantsCount());
                }

                writer.write(line.toString());
                writer.newLine();
            }
        }
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }

        if (value.contains(",")
                || value.contains("\"")
                || value.contains("\n")
                || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }

        return value;
    }
}
