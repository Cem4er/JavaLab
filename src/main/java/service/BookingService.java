package service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import StorageUtil.CsvReader;
import StorageUtil.CsvWriter;
import model.MeetingRecords;

public class BookingService {
    private List<MeetingRecords> records = new ArrayList<>();
    private final CsvReader csvReader = new CsvReader();
    private final CsvWriter csvWriter = new CsvWriter();

    public void loadFromFile(String filePath) throws IOException {
        this.records = csvReader.readFile(filePath);
    }

    public void saveToFile(String filePath) throws IOException {
        csvWriter.writeFile(filePath, this.records);
    }

    public List<MeetingRecords> getRecords() {
        return records;
    }
}