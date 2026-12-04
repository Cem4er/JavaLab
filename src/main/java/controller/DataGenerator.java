package controller;

import dataStructure.BookingTree;
import javafx.concurrent.Task;
import model.Booking;
import model.MeetingRecords;
import model.RegularBooking;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public class DataGenerator {

    private static final String[] EMPLOYEES = {
            "Иван Иванов",
            "Анна Петрова",
            "Алексей Смирнов",
            "Мария Соколова",
            "Дмитрий Козлов",
            "Елена Новикова",
            "Сергей Морозов",
            "Ольга Волкова"
    };

    public Task<BookingTree<MeetingRecords>> createGenerationTask(
            int count,
            int startId,
            int startRoom,
            MeetingRecords[] existingRecords,
            Comparator<MeetingRecords> comparator
    ) {
        return new Task<>() {

            @Override
            protected BookingTree<MeetingRecords> call() {
                Random random = new Random();
                List<MeetingRecords> allRecords = new ArrayList<>(
                        existingRecords.length + count
                );
                Collections.addAll(allRecords, existingRecords);

                for (int i = 0; i < count; i++) {
                    if (isCancelled()) {
                        return null;
                    }

                    int id = startId + i;
                    int room = startRoom + i;

                    String employee = EMPLOYEES[
                            random.nextInt(EMPLOYEES.length)
                    ];

                    LocalDate date = LocalDate.now()
                            .plusDays(random.nextInt(721) - 360);

                    int startHour = 8 + random.nextInt(10);

                    LocalTime start = LocalTime.of(startHour, 0);
                    LocalTime end = start.plusHours(1);

                    MeetingRecords record;

                    if (random.nextInt(5) == 0) {
                        record = new RegularBooking(
                                id,
                                room,
                                employee,
                                date,
                                start,
                                end,
                                generateWeekdays(random)
                        );
                    } else {
                        record = new Booking(
                                id,
                                room,
                                employee,
                                date,
                                start,
                                end
                        );
                    }

                    allRecords.add(record);
                    updateProgress(
                            i + 1,
                            count + existingRecords.length + count
                    );
                    updateMessage(
                            "Сгенерировано записей: " + (i + 1)
                                    + " / " + count
                    );
                }

                if (isCancelled()) {
                    return null;
                }

                Collections.shuffle(allRecords, random);

                BookingTree<MeetingRecords> generatedTree =
                        new BookingTree<>(comparator);

                int total = allRecords.size();
                int inserted = 0;

                for (MeetingRecords record : allRecords) {
                    if (isCancelled()) {
                        return null;
                    }

                    generatedTree.insert(record);
                    inserted++;

                    updateProgress(count + inserted, count + total);
                    updateMessage(
                            "Построение дерева: " + inserted + " / " + total
                    );
                }

                updateProgress(1, 1);
                updateMessage(
                        "Готово. Всего записей: " + generatedTree.getSize()
                );

                return generatedTree;
            }
        };
    }

    private DayOfWeek[] generateWeekdays(Random random) {
        DayOfWeek[] weekdays = DayOfWeek.values();
        boolean[] selected = new boolean[weekdays.length];
        int count = 1 + random.nextInt(3);
        DayOfWeek[] result = new DayOfWeek[count];
        int index = 0;

        while (index < count) {
            int dayIndex = random.nextInt(weekdays.length);

            if (!selected[dayIndex]) {
                selected[dayIndex] = true;
                result[index] = weekdays[dayIndex];
                index++;
            }
        }

        return result;
    }
}
