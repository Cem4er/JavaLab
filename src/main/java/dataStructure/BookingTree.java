
package dataStructure;

import java.util.Comparator;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

import model.MeetingRecords;

public class BookingTree<T extends MeetingRecords> {

    private Node<T> root;
    private int size;

    private final Comparator<? super T> comparator;

    public BookingTree(Comparator<? super T> comparator) {
        if (comparator == null) {
            throw new IllegalArgumentException(
                    "Компаратор не может быть null"
            );
        }

        this.root = null;
        this.size = 0;
        this.comparator = comparator;
    }



    public int getSize() {
        return size;
    }

    public boolean isEmpty() {
        return root == null;
    }

    public Node<T> getRootNode() {
        return root;
    }



    public boolean insert(T data) {
        if (data == null) {
            throw new IllegalArgumentException("Данные не могут быть null");
        }

        if (search(data) != null) {
            return false;
        }

        root = insertNode(root, data);
        size++;

        return true;
    }

    private Node<T> insertNode(Node<T> current, T data) {

        if (current == null) {
            return new Node<>(data);
        }

        int comparison = comparator.compare(data, current.getData());

        if (comparison < 0) {
            current.setLeft(
                    insertNode(current.getLeft(), data)
            );
        }
        else if (comparison > 0) {
            current.setRight(
                    insertNode(current.getRight(), data)
            );
        }

        current.updateMaxEnd();

        return current;
    }



    public T search(T data) {
        if (data == null) {
            throw new IllegalArgumentException(
                    "Данные для поиска не могут быть null"
            );
        }

        Node<T> current = root;

        while (current != null) {

            int comparison = comparator.compare(
                    data,
                    current.getData()
            );

            if (comparison == 0) {
                return current.getData();
            }

            if (comparison < 0) {
                current = current.getLeft();
            }
            else {
                current = current.getRight();
            }
        }

        return null;
    }

    public boolean contains(T data) {
        return search(data) != null;
    }



    public boolean delete(T data) {
        if (data == null) {
            throw new IllegalArgumentException(
                    "Данные для удаления не могут быть null"
            );
        }

        if (search(data) == null) {
            return false;
        }

        root = deleteNode(root, data);
        size--;

        return true;
    }

    private Node<T> deleteNode(Node<T> current, T data) {

        if (current == null) {
            return null;
        }

        int comparison = comparator.compare(
                data,
                current.getData()
        );

        if (comparison < 0) {

            current.setLeft(
                    deleteNode(current.getLeft(), data)
            );

        } else if (comparison > 0) {

            current.setRight(
                    deleteNode(current.getRight(), data)
            );

        } else {


            if (current.getLeft() == null
                    && current.getRight() == null) {
                return null;
            }


            if (current.getLeft() == null) {
                return current.getRight();
            }


            if (current.getRight() == null) {
                return current.getLeft();
            }


            Node<T> successor = findMin(current.getRight());

            Node<T> replacement = new Node<>(
                    successor.getData()
            );

            replacement.setLeft(current.getLeft());

            replacement.setRight(
                    deleteNode(
                            current.getRight(),
                            successor.getData()
                    )
            );

            replacement.updateMaxEnd();

            return replacement;
        }

        current.updateMaxEnd();

        return current;
    }

    private Node<T> findMin(Node<T> current) {

        while (current.getLeft() != null) {
            current = current.getLeft();
        }

        return current;
    }



    public MeetingRecords[] findOverlapping(
            LocalDate date,
            LocalTime start,
            LocalTime end
    ) {
        validateInterval(date, start, end);

        MeetingRecords[] result = new MeetingRecords[size];

        int count = findOverlapping(
                root,
                LocalDateTime.of(date, start),
                LocalDateTime.of(date, end),
                result,
                0
        );

        MeetingRecords[] exactResult =
                new MeetingRecords[count];

        System.arraycopy(
                result,
                0,
                exactResult,
                0,
                count
        );

        return exactResult;
    }

    private int findOverlapping(
            Node<T> node,
            LocalDateTime searchStart,
            LocalDateTime searchEnd,
            MeetingRecords[] result,
            int count
    ) {

        if (node == null || !node.getMaxEnd().isAfter(searchStart)) {
            return count;
        }


        count = findOverlapping(
                node.getLeft(),
                searchStart,
                searchEnd,
                result,
                count
        );

        T booking = node.getData();

        LocalDateTime bookingStart = LocalDateTime.of(
                booking.getDate(),
                booking.getStartTime()
        );

        LocalDateTime bookingEnd = LocalDateTime.of(
                booking.getDate(),
                booking.getEndTime()
        );


        if (bookingStart.isBefore(searchEnd)
                && searchStart.isBefore(bookingEnd)) {

            result[count] = booking;
            count++;
        }


        if (bookingStart.isBefore(searchEnd)) {

            count = findOverlapping(
                    node.getRight(),
                    searchStart,
                    searchEnd,
                    result,
                    count
            );
        }

        return count;
    }



    public MeetingRecords[] findRoomConflicts(
            int room,
            LocalDate date,
            LocalTime start,
            LocalTime end
    ) {
        if (room <= 0) {
            throw new IllegalArgumentException(
                    "Номер комнаты должен быть положительным"
            );
        }

        MeetingRecords[] overlapping = findOverlapping(
                date,
                start,
                end
        );

        int count = 0;

        for (MeetingRecords booking : overlapping) {
            if (booking.getRoom() == room) {
                count++;
            }
        }

        MeetingRecords[] result =
                new MeetingRecords[count];

        int index = 0;

        for (MeetingRecords booking : overlapping) {
            if (booking.getRoom() == room) {
                result[index] = booking;
                index++;
            }
        }

        return result;
    }

    public boolean hasRoomConflict(
            int room,
            LocalDate date,
            LocalTime start,
            LocalTime end
    ) {
        return findRoomConflicts(
                room,
                date,
                start,
                end
        ).length > 0;
    }



    public MeetingRecords[] toArray() {
        MeetingRecords[] result =
                new MeetingRecords[size];

        int[] index = {0};

        fillArray(root, result, index);

        return result;
    }

    private void fillArray(
            Node<T> node,
            MeetingRecords[] result,
            int[] index
    ) {
        if (node == null) {
            return;
        }

        fillArray(node.getLeft(), result, index);

        result[index[0]] = node.getData();
        index[0]++;

        fillArray(node.getRight(), result, index);
    }




    public void clear() {
        root = null;
        size = 0;
    }



    private void validateInterval(
            LocalDate date,
            LocalTime start,
            LocalTime end
    ) {
        if (date == null || start == null || end == null) {
            throw new IllegalArgumentException(
                    "Дата и время не могут быть null"
            );
        }

        if (!start.isBefore(end)) {
            throw new IllegalArgumentException(
                    "Время начала должно быть раньше времени окончания"
            );
        }
    }
}
