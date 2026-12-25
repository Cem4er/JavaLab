package service;

import model.Editable;
import model.MeetingRecords;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;
import java.time.LocalDate;
import java.time.LocalTime;

@Service
public class BookingService implements BookingGateway {

    private final BookingStore store;
    private Runnable[] changeListeners = new Runnable[0];

    public BookingService(BookingStore store) {
        this.store = store;
    }

    public synchronized MeetingRecords[] findAll() {
        return store.findAll();
    }


    public synchronized void replaceAll(MeetingRecords[] records) {
        if (records == null) {
            throw new IllegalArgumentException("Массив записей не может быть null");
        }

        for (MeetingRecords record : records) {
            validateRecord(record);
        }

        store.replaceAll(records);
        notifyChangeListeners();
    }

    public synchronized void addChangeListener(Runnable listener) {
        if (listener == null) {
            throw new IllegalArgumentException("Обработчик изменений не может быть null");
        }

        for (Runnable existing : changeListeners) {
            if (existing == listener) {
                return;
            }
        }

        Runnable[] updatedListeners = new Runnable[changeListeners.length + 1];
        System.arraycopy(changeListeners, 0, updatedListeners, 0, changeListeners.length);
        updatedListeners[changeListeners.length] = listener;
        changeListeners = updatedListeners;
    }

    public synchronized void removeChangeListener(Runnable listener) {
        if (listener == null || changeListeners.length == 0) {
            return;
        }

        int index = -1;

        for (int i = 0; i < changeListeners.length; i++) {
            if (changeListeners[i] == listener) {
                index = i;
                break;
            }
        }

        if (index < 0) {
            return;
        }

        Runnable[] updatedListeners = new Runnable[changeListeners.length - 1];
        System.arraycopy(changeListeners, 0, updatedListeners, 0, index);
        System.arraycopy(
                changeListeners,
                index + 1,
                updatedListeners,
                index,
                changeListeners.length - index - 1
        );
        changeListeners = updatedListeners;
    }

    private void notifyChangeListeners() {
        Runnable[] listeners = changeListeners.clone();

        for (Runnable listener : listeners) {
            try {
                listener.run();
            } catch (RuntimeException ex) {
                System.err.println("Не удалось уведомить слушателя изменений: " + ex.getMessage());
            }
        }
    }

    public synchronized boolean hasRoomConflict(
            MeetingRecords candidate,
            Integer excludedId
    ) {
        if (candidate == null) {
            throw new IllegalArgumentException("Запись не может быть null");
        }

        return store.hasRoomConflict(candidate, excludedId);
    }

    public synchronized MeetingRecords[] findOverlapping(
            LocalDate date,
            LocalTime start,
            LocalTime end
    ) {
        return store.findOverlapping(date, start, end);
    }

    public synchronized MeetingRecords[] findRoomConflicts(
            int room,
            LocalDate date,
            LocalTime start,
            LocalTime end
    ) {
        return store.findRoomConflicts(room, date, start, end);
    }

    public synchronized boolean hasRoomConflict(
            int room,
            LocalDate date,
            LocalTime start,
            LocalTime end
    ) {
        return store.hasRoomConflict(room, date, start, end);
    }

    public synchronized MeetingRecords findById(int id) {
        MeetingRecords record = store.findById(id);

        if (record == null) {
            throw new NoSuchElementException(
                    "Запись с ID " + id + " не найдена"
            );
        }

        return record;
    }

    public synchronized MeetingRecords add(MeetingRecords record) {
        validateRecord(record);
        store.add(record);
        notifyChangeListeners();

        return record;
    }

    public synchronized MeetingRecords update(
            int id,
            MeetingRecords updatedRecord
    ) {
        MeetingRecords existing = findById(id);

        if (!(existing instanceof Editable)) {
            throw new UnsupportedOperationException(
                    "Данный тип записи нельзя редактировать"
            );
        }

        if (!(updatedRecord instanceof Editable)) {
            throw new UnsupportedOperationException(
                    "Обновлённая запись должна поддерживать Editable"
            );
        }

        if (updatedRecord.getId() != id) {
            throw new IllegalArgumentException(
                    "ID записи не должен изменяться"
            );
        }

        validateRecord(updatedRecord);
        MeetingRecords result = store.update(id, updatedRecord);
        notifyChangeListeners();

        return result;
    }

    public synchronized void delete(int id) {
        if (!store.delete(id)) {
            throw new NoSuchElementException(
                    "Запись с ID " + id + " не найдена"
            );
        }

        notifyChangeListeners();
    }

    private void validateRecord(MeetingRecords record) {
        if (record == null) {
            throw new IllegalArgumentException(
                    "Запись не может быть null"
            );
        }

        if (record.getId() < 0) {
            throw new IllegalArgumentException(
                    "ID не может быть отрицательным"
            );
        }

        if (record.getRoom() <= 0) {
            throw new IllegalArgumentException(
                    "Номер комнаты должен быть положительным"
            );
        }

        if (record.getEmployee() == null || record.getEmployee().isBlank()) {
            throw new IllegalArgumentException(
                    "Не указано имя сотрудника"
            );
        }

        if (record.getDate() == null) {
            throw new IllegalArgumentException(
                    "Не указана дата"
            );
        }

        if (record.getStartTime() == null || record.getEndTime() == null) {
            throw new IllegalArgumentException(
                    "Не указано время бронирования"
            );
        }

        if (!record.getStartTime().isBefore(record.getEndTime())) {
            throw new IllegalArgumentException(
                    "Время начала должно быть раньше времени окончания"
            );
        }

        if (record.getParticipantsCount() <= 0) {
            throw new IllegalArgumentException(
                    "Количество участников должно быть положительным"
            );
        }

        if (record instanceof Editable editable) {
            String[] errors = editable.validate();

            if (errors.length > 0) {
                throw new IllegalArgumentException(
                        String.join("; ", errors)
                );
            }
        }
    }
}
