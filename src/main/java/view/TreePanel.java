
package view;

import dataStructure.BookingTree;
import dataStructure.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.control.ScrollPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import model.MeetingRecords;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public class TreePanel extends ScrollPane {

    private static final double MARGIN = 50;
    private static final double MAX_CANVAS_WIDTH = 5000;
    private static final double MAX_CANVAS_HEIGHT = 3500;

    private static final int MAX_VISIBLE_NODES = 100;
    private static final int MAX_VISIBLE_DEPTH = 99;

    private static final double NODE_SIZE = 32;
    private static final double MAX_HORIZONTAL_GAP = 120;
    private static final double MAX_VERTICAL_GAP = 90;

    private final Canvas canvas = new Canvas();

    private Node<MeetingRecords> highlightedNode;

    private static class NodePosition<T extends MeetingRecords> {
        private final Node<T> node;
        private final double x;
        private final double y;
        private final int depth;

        private NodePosition(Node<T> node, double x, double y, int depth) {
            this.node = node;
            this.x = x;
            this.y = y;
            this.depth = depth;
        }
    }

    private static class LayoutEntry<T extends MeetingRecords> {
        private final Node<T> node;
        private final int depth;

        private LayoutEntry(Node<T> node, int depth) {
            this.node = node;
            this.depth = depth;
        }
    }

    private static class TraversalEntry<T extends MeetingRecords> {
        private final Node<T> node;
        private final int depth;
        private final boolean visited;

        private TraversalEntry(Node<T> node, int depth, boolean visited) {
            this.node = node;
            this.depth = depth;
            this.visited = visited;
        }
    }

    private final List<NodePosition<MeetingRecords>> positions =
            new ArrayList<>();

    private final Map<Node<MeetingRecords>, NodePosition<MeetingRecords>>
            positionMap = new IdentityHashMap<>();

    private final Map<Node<MeetingRecords>, Boolean> visibleNodes =
            new IdentityHashMap<>();

    public TreePanel() {
        setContent(canvas);
        setPannable(true);
        setFitToHeight(false);
        setFitToWidth(false);
        setStyle("-fx-background-color: white;");
    }

    public void highlightNode(
            BookingTree<MeetingRecords> tree,
            Node<MeetingRecords> node
    ) {
        highlightedNode = node;
        redraw(tree);
    }

    public void redraw(BookingTree<MeetingRecords> tree) {
        positions.clear();
        positionMap.clear();
        visibleNodes.clear();

        if (tree == null || tree.isEmpty()) {
            drawEmptyTree();
            return;
        }

        selectVisibleNodes(tree.getRootNode());
        calculatePositions(tree.getRootNode());

        if (positions.isEmpty()) {
            drawEmptyTree();
            return;
        }

        int visibleCount = positions.size();
        int maxDepth = 0;

        for (NodePosition<MeetingRecords> position : positions) {
            maxDepth = Math.max(maxDepth, position.depth);
        }

        double horizontalGap = Math.min(
                MAX_HORIZONTAL_GAP,
                (MAX_CANVAS_WIDTH - MARGIN * 2) / visibleCount
        );

        double verticalGap = Math.min(
                MAX_VERTICAL_GAP,
                (MAX_CANVAS_HEIGHT - MARGIN * 2 - 60)
                        / Math.max(1, maxDepth + 1)
        );

        double width = Math.max(
                900,
                Math.min(
                        MAX_CANVAS_WIDTH,
                        MARGIN * 2 + visibleCount * horizontalGap
                )
        );

        double height = Math.max(
                300,
                Math.min(
                        MAX_CANVAS_HEIGHT,
                        MARGIN * 2 + (maxDepth + 1) * verticalGap + 60
                )
        );

        for (int i = 0; i < positions.size(); i++) {
            NodePosition<MeetingRecords> old = positions.get(i);

            double x = MARGIN + i * horizontalGap
                    + (horizontalGap - NODE_SIZE) / 2;

            double y = MARGIN + old.depth * verticalGap + 20;

            NodePosition<MeetingRecords> updated =
                    new NodePosition<>(
                            old.node,
                            x,
                            y,
                            old.depth
                    );

            positions.set(i, updated);
            positionMap.put(updated.node, updated);
        }

        canvas.setWidth(width);
        canvas.setHeight(height);

        GraphicsContext gc = canvas.getGraphicsContext2D();

        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, width, height);

        drawConnections(gc);
        drawNodes(gc);

        scrollToHighlightedNode();

        if (tree.getSize() > visibleCount) {
            gc.setFill(Color.DARKRED);
            gc.setFont(Font.font(13));

            gc.fillText(
                    "Показано " + visibleCount + " из "
                            + tree.getSize() + " записей",
                    MARGIN,
                    25
            );
        }
    }

    private void selectVisibleNodes(Node<MeetingRecords> root) {
        if (highlightedNode != null) {
            List<Node<MeetingRecords>> path = new ArrayList<>();

            if (findPath(root, highlightedNode, path)
                    && path.size() <= MAX_VISIBLE_NODES) {
                for (Node<MeetingRecords> node : path) {
                    visibleNodes.put(node, true);
                }
            }
        }

        ArrayDeque<LayoutEntry<MeetingRecords>> queue =
                new ArrayDeque<>();

        Map<Node<MeetingRecords>, Boolean> queued = new IdentityHashMap<>();
        queue.add(new LayoutEntry<>(root, 0));
        queued.put(root, true);

        while (!queue.isEmpty()
                && visibleNodes.size() < MAX_VISIBLE_NODES) {

            LayoutEntry<MeetingRecords> entry = queue.remove();

            if (entry.depth > MAX_VISIBLE_DEPTH) {
                continue;
            }

            Node<MeetingRecords> node = entry.node;
            visibleNodes.put(node, true);

            if (node.getLeft() != null
                    && !queued.containsKey(node.getLeft())) {
                queue.add(
                        new LayoutEntry<>(
                                node.getLeft(),
                                entry.depth + 1
                        )
                );
                queued.put(node.getLeft(), true);
            }

            if (node.getRight() != null
                    && !queued.containsKey(node.getRight())) {
                queue.add(
                        new LayoutEntry<>(
                                node.getRight(),
                                entry.depth + 1
                        )
                );
                queued.put(node.getRight(), true);
            }
        }
    }

    private boolean findPath(
            Node<MeetingRecords> current,
            Node<MeetingRecords> target,
            List<Node<MeetingRecords>> path
    ) {
        if (current == null) {
            return false;
        }

        path.add(current);

        if (current == target) {
            return true;
        }

        if (findPath(current.getLeft(), target, path)
                || findPath(current.getRight(), target, path)) {
            return true;
        }

        path.remove(path.size() - 1);
        return false;
    }

    private void scrollToHighlightedNode() {
        if (highlightedNode == null || !positionMap.containsKey(highlightedNode)) {
            return;
        }

        Platform.runLater(() -> {
            NodePosition<MeetingRecords> position =
                    positionMap.get(highlightedNode);

            if (position == null) {
                return;
            }

            Bounds viewport = getViewportBounds();
            double viewportWidth = viewport.getWidth();
            double viewportHeight = viewport.getHeight();

            double maxHorizontalScroll = Math.max(
                    0,
                    canvas.getWidth() - viewportWidth
            );

            double maxVerticalScroll = Math.max(
                    0,
                    canvas.getHeight() - viewportHeight
            );

            double targetX = position.x + NODE_SIZE / 2 - viewportWidth / 2;
            double targetY = position.y + NODE_SIZE / 2 - viewportHeight / 2;

            double horizontalFraction = maxHorizontalScroll == 0
                    ? 0
                    : Math.max(0, Math.min(1, targetX / maxHorizontalScroll));

            double verticalFraction = maxVerticalScroll == 0
                    ? 0
                    : Math.max(0, Math.min(1, targetY / maxVerticalScroll));

            setHvalue(
                    getHmin()
                            + horizontalFraction * (getHmax() - getHmin())
            );

            setVvalue(
                    getVmin()
                            + verticalFraction * (getVmax() - getVmin())
            );
        });
    }

    private void calculatePositions(Node<MeetingRecords> root) {
        ArrayDeque<TraversalEntry<MeetingRecords>> stack =
                new ArrayDeque<>();

        stack.push(
                new TraversalEntry<>(
                        root,
                        0,
                        false
                )
        );

        while (!stack.isEmpty()) {
            TraversalEntry<MeetingRecords> entry = stack.pop();

            Node<MeetingRecords> node = entry.node;

            if (!visibleNodes.containsKey(node)) {
                continue;
            }

            if (entry.visited) {
                positions.add(
                        new NodePosition<>(
                                node,
                                0,
                                0,
                                entry.depth
                        )
                );
            } else {
                if (node.getRight() != null
                        && visibleNodes.containsKey(node.getRight())) {
                    stack.push(
                            new TraversalEntry<>(
                                    node.getRight(),
                                    entry.depth + 1,
                                    false
                            )
                    );
                }

                stack.push(
                        new TraversalEntry<>(
                                node,
                                entry.depth,
                                true
                        )
                );

                if (node.getLeft() != null
                        && visibleNodes.containsKey(node.getLeft())) {
                    stack.push(
                            new TraversalEntry<>(
                                    node.getLeft(),
                                    entry.depth + 1,
                                    false
                            )
                    );
                }
            }
        }
    }

    private void drawEmptyTree() {
        canvas.setWidth(900);
        canvas.setHeight(300);

        GraphicsContext gc = canvas.getGraphicsContext2D();

        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, 900, 300);

        gc.setFill(Color.GRAY);
        gc.setFont(Font.font(18));
        gc.fillText("Дерево пустое", 350, 150);
    }

    private void drawConnections(GraphicsContext gc) {
        gc.setStroke(Color.GRAY);
        gc.setLineWidth(1.5);

        for (NodePosition<MeetingRecords> position : positions) {
            Node<MeetingRecords> node = position.node;

            drawConnection(gc, position, node.getLeft());
            drawConnection(gc, position, node.getRight());
        }
    }

    private void drawConnection(
            GraphicsContext gc,
            NodePosition<MeetingRecords> parent,
            Node<MeetingRecords> childNode
    ) {
        if (childNode == null) {
            return;
        }

        NodePosition<MeetingRecords> child =
                positionMap.get(childNode);

        if (child == null) {
            return;
        }

        gc.strokeLine(
                parent.x + NODE_SIZE / 2,
                parent.y + NODE_SIZE,
                child.x + NODE_SIZE / 2,
                child.y
        );
    }

    private void drawNodes(GraphicsContext gc) {
        for (NodePosition<MeetingRecords> position : positions) {
            MeetingRecords booking = position.node.getData();

            double x = position.x;
            double y = position.y;

            drawDate(gc, booking, x, y);
            drawNodeId(gc, position, booking, x, y);
            drawTime(gc, booking, x, y);
            drawMaxEnd(gc, position, x, y);
        }
    }

    private void drawDate(
            GraphicsContext gc,
            MeetingRecords booking,
            double x,
            double y
    ) {
        String date = booking.getDate()
                .format(MeetingRecords.DATE_FORMATTER);

        gc.setFill(Color.DARKSLATEGRAY);
        gc.setFont(Font.font(9));

        drawCenteredText(
                gc,
                date,
                x + NODE_SIZE / 2,
                y - 9
        );
    }

    private void drawNodeId(
            GraphicsContext gc,
            NodePosition<MeetingRecords> position,
            MeetingRecords booking,
            double x,
            double y
    ) {
        boolean highlighted = position.node == highlightedNode;

        gc.setFill(highlighted ? Color.GOLD : Color.LIGHTBLUE);
        gc.fillRoundRect(
                x,
                y,
                NODE_SIZE,
                NODE_SIZE,
                5,
                5
        );

        gc.setStroke(highlighted ? Color.ORANGERED : Color.DARKBLUE);
        gc.setLineWidth(highlighted ? 3 : 1.5);

        gc.strokeRoundRect(
                x,
                y,
                NODE_SIZE,
                NODE_SIZE,
                5,
                5
        );

        gc.setFill(Color.BLACK);
        gc.setFont(Font.font(11));

        drawCenteredText(
                gc,
                String.valueOf(booking.getId()),
                x + NODE_SIZE / 2,
                y + 21
        );
    }

    private void drawTime(
            GraphicsContext gc,
            MeetingRecords booking,
            double x,
            double y
    ) {
        String time = booking.getStartTime()
                .format(MeetingRecords.TIME_FORMATTER)
                + " - "
                + booking.getEndTime()
                .format(MeetingRecords.TIME_FORMATTER);

        gc.setFill(Color.DARKSLATEGRAY);
        gc.setFont(Font.font(9));

        drawCenteredText(
                gc,
                time,
                x + NODE_SIZE / 2,
                y + NODE_SIZE + 13
        );
    }

    private void drawMaxEnd(
            GraphicsContext gc,
            NodePosition<MeetingRecords> position,
            double x,
            double y
    ) {
        LocalDateTime maxEnd = position.node.getMaxEnd();

        String text = "maxEnd: "
                + maxEnd.format(MeetingRecords.DATE_FORMATTER)
                + " "
                + maxEnd.format(MeetingRecords.TIME_FORMATTER);

        gc.setFill(Color.DARKRED);
        gc.setFont(Font.font(8));

        gc.fillText(
                text,
                x + NODE_SIZE + 5,
                y + NODE_SIZE / 2 + 3
        );
    }

    private void drawCenteredText(
            GraphicsContext gc,
            String text,
            double centerX,
            double y
    ) {
        double textWidth = gc.getFont().getSize()
                * text.length() * 0.55;

        gc.fillText(
                text,
                centerX - textWidth / 2,
                y
        );
    }
}
