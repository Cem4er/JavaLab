package service;

import dataStructure.BookingTree;
import model.MeetingRecords;

import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

@Repository
public class BookingStore {

    private final Comparator<MeetingRecords> bookingComparator =
            Comparator.comparing(MeetingRecords::getDate)
                    .thenComparing(MeetingRecords::getStartTime)
                    .thenComparingInt(MeetingRecords::getRoom)
                    .thenComparingInt(MeetingRecords::getId);

    private BookingTree<MeetingRecords> bookingTree =
            new BookingTree<>(bookingComparator);

    public synchronized MeetingRecords[] findAll() {
        return bookingTree.toArray();
    }

    public synchronized MeetingRecords[] findOverlapping(
            LocalDate date,
            LocalTime start,
            LocalTime end
    ) {
        return bookingTree.findOverlapping(date, start, end);
    }

    public synchronized MeetingRecords[] findRoomConflicts(
            int room,
            LocalDate date,
            LocalTime start,
            LocalTime end
    ) {
        return bookingTree.findRoomConflicts(room, date, start, end);
    }

    public synchronized boolean hasRoomConflict(
            int room,
            LocalDate date,
            LocalTime start,
            LocalTime end
    ) {
        return bookingTree.hasRoomConflict(room, date, start, end);
    }

    public synchronized MeetingRecords findById(int id) {
        for (MeetingRecords record : bookingTree.toArray()) {
            if (record.getId() == id) {
                return record;
            }
        }

        return null;
    }

    public synchronized void add(MeetingRecords record) {
        if (findById(record.getId()) != null) {
            throw new IllegalStateException(
                    "Запись с ID " + record.getId() + " уже существует"
            );
        }

        if (hasRoomConflict(record, null)) {
            throw new IllegalStateException(
                    "В выбранное время комната уже забронирована"
            );
        }

        if (!bookingTree.insert(record)) {
            throw new IllegalStateException(
                    "Не удалось добавить запись в дерево"
            );
        }
    }

    public synchronized MeetingRecords update(
            int id,
            MeetingRecords updatedRecord
    ) {
        MeetingRecords existing = findById(id);

        if (existing == null) {
            return null;
        }

        if (updatedRecord.getId() != id) {
            throw new IllegalArgumentException(
                    "ID записи не должен изменяться"
            );
        }

        if (hasRoomConflict(updatedRecord, id)) {
            throw new IllegalStateException(
                    "В выбранное время комната уже забронирована"
            );
        }

        if (!bookingTree.delete(existing)) {
            throw new IllegalStateException(
                    "Не удалось удалить старую запись"
            );
        }

        if (!bookingTree.insert(updatedRecord)) {
            bookingTree.insert(existing);

            throw new IllegalStateException(
                    "Не удалось добавить обновлённую запись"
            );
        }

        return updatedRecord;
    }

    public synchronized boolean delete(int id) {
        MeetingRecords existing = findById(id);

        return existing != null && bookingTree.delete(existing);
    }

    public synchronized boolean hasRoomConflict(
            MeetingRecords candidate,
            Integer excludedId
    ) {
        MeetingRecords[] conflicts = bookingTree.findRoomConflicts(
                candidate.getRoom(),
                candidate.getDate(),
                candidate.getStartTime(),
                candidate.getEndTime()
        );

        for (MeetingRecords conflict : conflicts) {
            if (excludedId == null || conflict.getId() != excludedId) {
                return true;
            }
        }

        return false;
    }


    public synchronized void replaceAll(MeetingRecords[] records) {
        if (records == null) {
            throw new IllegalArgumentException("Массив записей не может быть null");
        }

        BookingTree<MeetingRecords> replacement =
                new BookingTree<>(bookingComparator);
        Set<Integer> ids = new HashSet<>();

        for (MeetingRecords record : records) {
            if (record == null) {
                throw new IllegalArgumentException("Запись не может быть null");
            }

            if (!ids.add(record.getId())) {
                throw new IllegalStateException(
                        "Запись с ID " + record.getId() + " уже существует"
                );
            }

            MeetingRecords[] conflicts = replacement.findRoomConflicts(
                    record.getRoom(),
                    record.getDate(),
                    record.getStartTime(),
                    record.getEndTime()
            );

            if (conflicts.length > 0) {
                throw new IllegalStateException(
                        "В выбранное время комната уже забронирована"
                );
            }

            if (!replacement.insert(record)) {
                throw new IllegalStateException(
                        "Не удалось добавить запись в дерево"
                );
            }
        }

        bookingTree = replacement;
    }

    public synchronized int size() {
        return bookingTree.getSize();
    }
}
