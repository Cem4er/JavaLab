package api;

import StorageUtil.Serialization.BinarySerializer;
import StorageUtil.Serialization.JsonSerializer;
import StorageUtil.Serialization.Serializer;
import model.Booking;
import model.MeetingRecords;
import model.PastBooking;
import model.RegularBooking;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import service.BookingService;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;

@RestController
@RequestMapping("/api/bookings")
public class BookingRestController {

    private final BookingService service;
    private final Serializer jsonSerializer = new JsonSerializer();
    private final Serializer binarySerializer = new BinarySerializer();

    public BookingRestController(BookingService service) {
        this.service = service;
    }

    @GetMapping
    public MeetingRecords[] findAll(
            @RequestParam(required = false) Integer id,
            @RequestParam(required = false) Integer room,
            @RequestParam(required = false) String employee,
            @RequestParam(required = false) String purpose,
            @RequestParam(required = false) Integer participantsCount,
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) LocalTime startTime,
            @RequestParam(required = false) LocalTime endTime,
            @RequestParam(required = false) String recordType
    ) {
        MeetingRecords[] records = service.findAll();
        MeetingRecords[] filteredRecords = new MeetingRecords[records.length];
        int count = 0;

        for (MeetingRecords record : records) {
            if (matchesFilters(
                    record,
                    id,
                    room,
                    employee,
                    purpose,
                    participantsCount,
                    date,
                    startTime,
                    endTime,
                    recordType
            )) {
                filteredRecords[count] = record;
                count++;
            }
        }

        MeetingRecords[] result = new MeetingRecords[count];
        System.arraycopy(filteredRecords, 0, result, 0, count);

        return result;
    }

    @GetMapping("/overlapping")
    public MeetingRecords[] findOverlapping(
            @RequestParam LocalDate date,
            @RequestParam LocalTime startTime,
            @RequestParam LocalTime endTime
    ) {
        return service.findOverlapping(date, startTime, endTime);
    }

    @GetMapping("/room-conflicts")
    public MeetingRecords[] findRoomConflicts(
            @RequestParam int room,
            @RequestParam LocalDate date,
            @RequestParam LocalTime startTime,
            @RequestParam LocalTime endTime
    ) {
        return service.findRoomConflicts(room, date, startTime, endTime);
    }

    @GetMapping("/room-conflicts/check")
    public RoomConflictResult checkRoomConflict(
            @RequestParam int room,
            @RequestParam LocalDate date,
            @RequestParam LocalTime startTime,
            @RequestParam LocalTime endTime,
            @RequestParam(required = false) Integer excludedId
    ) {
        boolean conflict = service.hasRoomConflict(
                new Booking(0, room, "Проверка", date, startTime, endTime), excludedId
        );
        return new RoomConflictResult(room, date, startTime, endTime, conflict);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(
            @RequestParam String format,
            @RequestParam(defaultValue = "3") int version
    ) throws IOException {
        Serializer serializer = getSerializer(format);
        Path temporaryFile = Files.createTempFile("bookings-export-", "." + format);

        try {
            serializer.serialize(service.findAll(), temporaryFile, version);
            byte[] content = Files.readAllBytes(temporaryFile);
            MediaType contentType = format.equalsIgnoreCase("json")
                    ? MediaType.APPLICATION_JSON
                    : MediaType.APPLICATION_OCTET_STREAM;

            return ResponseEntity.ok()
                    .contentType(contentType)
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=bookings." + format
                    )
                    .body(content);
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    @PostMapping(value = "/import", consumes = MediaType.ALL_VALUE)
    public MeetingRecords[] importRecords(
            @RequestParam String format,
            @RequestBody byte[] content
    ) throws IOException {
        if (content == null || content.length == 0) {
            throw new IllegalArgumentException("Файл импорта пуст");
        }

        Serializer serializer = getSerializer(format);
        Path temporaryFile = Files.createTempFile("bookings-import-", "." + format);

        try {
            Files.write(temporaryFile, content);
            MeetingRecords[] records = serializer.deserialize(temporaryFile);
            service.replaceAll(records);
            return records;
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    @PutMapping
    public MeetingRecords[] replaceAll(@RequestBody MeetingRecords[] records) {
        service.replaceAll(records);
        return service.findAll();
    }

    @GetMapping("/{id}")
    public MeetingRecords findById(@PathVariable int id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<MeetingRecords> create(
            @RequestBody MeetingRecords record
    ) {
        MeetingRecords created = service.add(record);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public MeetingRecords update(
            @PathVariable int id,
            @RequestBody MeetingRecords record
    ) {
        return service.update(id, record);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private Serializer getSerializer(String format) {
        if (format == null) {
            throw new IllegalArgumentException("Не указан формат сериализации");
        }

        return switch (format.toLowerCase()) {
            case "json" -> jsonSerializer;
            case "bin" -> binarySerializer;
            default -> throw new IllegalArgumentException(
                    "Неподдерживаемый формат: " + format + ". Допустимые значения: json, bin"
            );
        };
    }

    private boolean matchesFilters(
            MeetingRecords record,
            Integer id,
            Integer room,
            String employee,
            String purpose,
            Integer participantsCount,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            String recordType
    ) {
        return (id == null || record.getId() == id)
                && (room == null || record.getRoom() == room)
                && (employee == null || record.getEmployee().toLowerCase()
                .contains(employee.toLowerCase()))
                && (purpose == null || record.getPurpose().toLowerCase()
                .contains(purpose.toLowerCase()))
                && (participantsCount == null
                || record.getParticipantsCount() == participantsCount)
                && (date == null || record.getDate().equals(date))
                && (startTime == null || record.getStartTime().equals(startTime))
                && (endTime == null || record.getEndTime().equals(endTime))
                && matchesType(record, recordType);
    }

    private boolean matchesType(
            MeetingRecords record,
            String recordType
    ) {
        if (recordType == null || recordType.isBlank()) {
            return true;
        }

        return switch (recordType) {
            case "booking" -> record.getClass() == Booking.class;
            case "regularBooking" -> record instanceof RegularBooking;
            case "pastBooking" -> record instanceof PastBooking;
            default -> false;
        };
    }

    public record RoomConflictResult(
            int room,
            LocalDate date,
            LocalTime startTime,
            LocalTime endTime,
            boolean conflict
    ) {
    }
}
