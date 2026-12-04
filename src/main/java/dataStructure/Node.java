package dataStructure;

import java.time.LocalDateTime;
import model.MeetingRecords;

public class Node<T extends MeetingRecords> {

    private final T data;
    private Node<T> left;
    private Node<T> right;
    private LocalDateTime maxEnd;

    public Node(T data) {
        if (data == null) {
            throw new IllegalArgumentException("Данные узла не могут быть null");
        }

        this.data = data;
        this.left = null;
        this.right = null;
        this.maxEnd = LocalDateTime.of(data.getDate(), data.getEndTime());
    }



    public T getData() {
        return data;
    }

    public Node<T> getLeft() {
        return left;
    }

    public Node<T> getRight() {
        return right;
    }

    public LocalDateTime getMaxEnd() {
        return maxEnd;
    }



    public void setLeft(Node<T> left) {
        this.left = left;
    }

    public void setRight(Node<T> right) {
        this.right = right;
    }



    public void updateMaxEnd() {
        LocalDateTime max = LocalDateTime.of(data.getDate(), data.getEndTime());

        if (left != null && left.getMaxEnd().isAfter(max)) {
            max = left.getMaxEnd();
        }

        if (right != null && right.getMaxEnd().isAfter(max)) {
            max = right.getMaxEnd();
        }

        this.maxEnd = max;
    }
}