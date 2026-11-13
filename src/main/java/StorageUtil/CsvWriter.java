package StorageUtil;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import model.Booking;
import model.ErrorBooking;
import model.MeetingRecords;
import model.PastBooking;
import model.RegularBooking;

public class CsvWriter {

    public void writeFile(String filePath, List<MeetingRecords> records) throws IOException {
        Path path = Path.of(filePath);

        try (BufferedWriter writer = Files.newBufferedWriter(path)) {
            // Записываем заголовок CSV
            writer.write("type,id,room,employee,data,start,end,weekdays");
            writer.newLine();

            for (MeetingRecords record : records) {
                String line = recordToCsvLine(record);
                if (line != null && !line.isBlank()) {
                    writer.write(line);
                    writer.newLine();
                }
            }
        }
    }

    private String recordToCsvLine(MeetingRecords record) {
        String dateStr = record.getDate() != null ? record.getDate().format(MeetingRecords.DATE_FORMATTER) : "";
        String startStr = record.getStartTime() != null ? record.getStartTime().format(MeetingRecords.TIME_FORMATTER) : "";
        String endStr = record.getEndTime() != null ? record.getEndTime().format(MeetingRecords.TIME_FORMATTER) : "";

        switch (record) {
            case RegularBooking reg -> {
                String weekdaysStr = reg.getWeekdays().stream()
                        .map(Enum::name)
                        .collect(Collectors.joining("|"));
                return String.format("REGULAR,%d,%d,%s,%s,%s,%s,%s",
                        reg.getId(), reg.getRoom(), reg.getEmployee(),
                        dateStr, startStr, endStr, weekdaysStr);
            }
            case PastBooking past -> {
                return String.format("PAST,%d,%d,%s,%s,%s,%s,",
                        past.getId(), past.getRoom(), past.getEmployee(),
                        dateStr, startStr, endStr);
            }
            case ErrorBooking err -> {
                // Убираем возможные запятые из текста ошибки, чтобы не сломать 8-колоночный формат CSV
                String safeReason = err.errorMessage() != null ? err.errorMessage().replace(",", ";") : "";
                return String.format("ERROR,%d,%d,%s,%s,%s,%s,%s",
                        err.getId(), err.getRoom(), err.getEmployee(),
                        dateStr, startStr, endStr, safeReason);
            }
            case Booking booking -> {
                return String.format("BOOKING,%d,%d,%s,%s,%s,%s,",
                        booking.getId(), booking.getRoom(), booking.getEmployee(),
                        dateStr, startStr, endStr);
            }
            default -> {
                return null;
            }
        }
    }
}