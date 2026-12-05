
package StorageUtil.Serialization;

import StorageUtil.CsvReader;
import StorageUtil.CsvWriter;
import model.Booking;
import model.MeetingRecords;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VersionBackwardCompatibilityTest {
    @TempDir
    Path tempDir;

    private MeetingRecords[] createRecords() {
        return new MeetingRecords[]{
                new Booking(
                        1,
                        101,
                        "Иван Иванов",
                        LocalDate.of(2026, 12, 1),
                        LocalTime.of(9, 0),
                        LocalTime.of(10, 0),
                        "Совещание отдела",
                        7
                )
        };
    }

    @Test
    void jsonSupportsSavingAndReadingPreviousVersions() throws Exception {
        JsonSerializer serializer = new JsonSerializer();

        for (int version = 1; version <= 2; version++) {
            Path file = tempDir.resolve("json-v" + version + ".json");

            serializer.serialize(createRecords(), file, version);

            assertEquals(version, serializer.getFileVersion(file));

            String content = Files.readString(file);

            if (version == 1) {
                assertFalse(content.contains("\"purpose\""));
            } else {
                assertTrue(content.contains("\"purpose\""));
            }

            assertFalse(content.contains("\"participantsCount\""));

            MeetingRecords[] restored = serializer.deserialize(file);

            assertEquals(1, restored.length);
            assertEquals(
                    version == 1 ? "Не указана" : "Совещание отдела",
                    restored[0].getPurpose()
            );
            assertEquals(1, restored[0].getParticipantsCount());
        }
    }

    @Test
    void binarySupportsSavingAndReadingPreviousVersions() throws Exception {
        BinarySerializer serializer = new BinarySerializer();

        for (int version = 1; version <= 2; version++) {
            Path file = tempDir.resolve("binary-v" + version + ".bin");

            serializer.serialize(createRecords(), file, version);

            assertEquals(version, serializer.getFileVersion(file));

            MeetingRecords[] restored = serializer.deserialize(file);

            assertEquals(1, restored.length);
            assertEquals(
                    version == 1 ? "Не указана" : "Совещание отдела",
                    restored[0].getPurpose()
            );
            assertEquals(1, restored[0].getParticipantsCount());
        }
    }

    @Test
    void csvSupportsSavingAndReadingPreviousVersions() throws Exception {
        CsvWriter writer = new CsvWriter();
        CsvReader reader = new CsvReader();

        for (int version = 1; version <= 2; version++) {
            Path file = tempDir.resolve("csv-v" + version + ".csv");

            writer.writeFile(file.toString(), createRecords(), version);

            assertEquals(version, reader.getFileVersion(file.toString()));

            String content = Files.readString(file);

            if (version == 1) {
                assertFalse(content.contains("purpose"));
            } else {
                assertTrue(content.contains("purpose"));
            }

            assertFalse(content.contains("participantsCount"));

            MeetingRecords[] restored = reader.readFile(file.toString());

            assertEquals(1, restored.length);
            assertEquals(
                    version == 1 ? "Не указана" : "Совещание отдела",
                    restored[0].getPurpose()
            );
            assertEquals(1, restored[0].getParticipantsCount());
        }
    }

    @Test
    void versionThreePreservesBothNewFields() throws Exception {
        MeetingRecords[] source = createRecords();

        JsonSerializer jsonSerializer = new JsonSerializer();
        BinarySerializer binarySerializer = new BinarySerializer();
        CsvWriter csvWriter = new CsvWriter();
        CsvReader csvReader = new CsvReader();

        Path jsonFile = tempDir.resolve("current.json");
        Path binaryFile = tempDir.resolve("current.bin");
        Path csvFile = tempDir.resolve("current.csv");

        jsonSerializer.serialize(source, jsonFile);
        binarySerializer.serialize(source, binaryFile);
        csvWriter.writeFile(csvFile.toString(), source);

        MeetingRecords[] jsonRecords = jsonSerializer.deserialize(jsonFile);
        MeetingRecords[] binaryRecords = binarySerializer.deserialize(binaryFile);
        MeetingRecords[] csvRecords = csvReader.readFile(csvFile.toString());

        assertEquals(3, jsonSerializer.getFileVersion(jsonFile));
        assertEquals(3, binarySerializer.getFileVersion(binaryFile));
        assertEquals(3, csvReader.getFileVersion(csvFile.toString()));

        assertEquals("Совещание отдела", jsonRecords[0].getPurpose());
        assertEquals(7, jsonRecords[0].getParticipantsCount());

        assertEquals("Совещание отдела", binaryRecords[0].getPurpose());
        assertEquals(7, binaryRecords[0].getParticipantsCount());

        assertEquals("Совещание отдела", csvRecords[0].getPurpose());
        assertEquals(7, csvRecords[0].getParticipantsCount());
    }
}
