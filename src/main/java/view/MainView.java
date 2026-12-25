package view;

import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import model.MeetingRecords;

public class MainView {

    private final BorderPane root = new BorderPane();

    private final TableView<MeetingRecords> bookingsTable =
            new TableView<>();

    private final TreePanel treePanel = new TreePanel();

    private final TableColumn<MeetingRecords, String> idColumn =
            new TableColumn<>("ID");

    private final TableColumn<MeetingRecords, String> typeColumn =
            new TableColumn<>("Тип");

    private final TableColumn<MeetingRecords, String> roomColumn =
            new TableColumn<>("Комната");

    private final TableColumn<MeetingRecords, String> employeeColumn =
            new TableColumn<>("Сотрудник");

    private final TableColumn<MeetingRecords, String> purposeColumn =
            new TableColumn<>("Цель бронирования");

    private final TableColumn<MeetingRecords, String> participantsCountColumn =
            new TableColumn<>("Число посетителей");

    private final TableColumn<MeetingRecords, String> dateColumn =
            new TableColumn<>("Дата");

    private final TableColumn<MeetingRecords, String> startColumn =
            new TableColumn<>("Начало");

    private final TableColumn<MeetingRecords, String> endColumn =
            new TableColumn<>("Конец");

    private final TableColumn<MeetingRecords, String> extraColumn =
            new TableColumn<>("Доп. Сведения");

    private final Button addButton = new Button("Добавить");
    private final Button editButton = new Button("Изменить");
    private final Button deleteButton = new Button("Удалить");
    private final Button refreshButton = new Button("Обновить");

    private final Button loadButton = new Button("Загрузить файл");
    private final Button saveButton = new Button("Сохранить файл");
    private final Button measurementsButton = new Button("Замеры");
    private final Button concurrencyButton = new Button("Конкурентность");

    private final TextField generationCountField = new TextField("100");
    private final Button generateButton = new Button("Сгенерировать");
    private final Button cancelGenerationButton = new Button("Отменить");

    private final DatePicker searchDatePicker = new DatePicker();
    private final Button searchDateButton = new Button("Найти по дате");

    private final Label statusLabel = new Label("Готово");

    private final ProgressBar progressBar = new ProgressBar(0);

    public MainView() {
        createLayout();
    }

    private void createLayout() {

        Label title = new Label("Бронирование Комнат");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        HBox editPanel = new HBox(
                10,
                addButton,
                editButton,
                deleteButton,
                refreshButton
        );

        editPanel.setAlignment(Pos.CENTER_LEFT);

        generationCountField.setPrefWidth(80);
        generationCountField.setPromptText("Количество");

        HBox generationPanel = new HBox(
                10,
                new Label("Количество строк:"),
                generationCountField,
                generateButton,
                cancelGenerationButton
        );

        generationPanel.setAlignment(Pos.CENTER_LEFT);
        cancelGenerationButton.setDisable(true);

        searchDatePicker.setPromptText("Выберите дату");
        searchDatePicker.setPrefWidth(140);

        HBox searchPanel = new HBox(
                10,
                searchDatePicker,
                searchDateButton
        );

        searchPanel.setAlignment(Pos.CENTER_LEFT);

        HBox filePanel = new HBox(
                10,
                loadButton,
                saveButton,
                measurementsButton,
                concurrencyButton
        );

        filePanel.setAlignment(Pos.CENTER_RIGHT);

        HBox toolbar = new HBox(
                15,
                editPanel,
                generationPanel,
                searchPanel,
                filePanel
        );

        toolbar.setAlignment(Pos.CENTER_LEFT);

        VBox topPanel = new VBox(
                15,
                title,
                toolbar
        );

        topPanel.setPadding(new Insets(15));

        bookingsTable.getColumns().addAll(
                idColumn,
                typeColumn,
                roomColumn,
                employeeColumn,
                purposeColumn,
                participantsCountColumn,
                dateColumn,
                startColumn,
                endColumn,
                extraColumn
        );

        bookingsTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        bookingsTable.setPlaceholder(
                new Label("Нет бронирований")
        );

        SplitPane centerPanel = new SplitPane(
                bookingsTable,
                treePanel
        );

        centerPanel.setOrientation(Orientation.VERTICAL);
        centerPanel.setDividerPositions(0.5);

        progressBar.setPrefWidth(180);
        progressBar.setVisible(false);
        progressBar.setManaged(false);

        HBox bottomPanel = new HBox(
                15,
                statusLabel,
                progressBar
        );

        bottomPanel.setPadding(new Insets(10));
        bottomPanel.setAlignment(Pos.CENTER_LEFT);

        root.setTop(topPanel);
        root.setCenter(centerPanel);
        root.setBottom(bottomPanel);

        root.setPadding(new Insets(10));
    }

    public Parent getRoot() {
        return root;
    }

    public TableView<MeetingRecords> getBookingsTable() {
        return bookingsTable;
    }

    public TreePanel getTreePanel() {
        return treePanel;
    }

    public Button getAddButton() {
        return addButton;
    }

    public Button getEditButton() {
        return editButton;
    }

    public Button getDeleteButton() {
        return deleteButton;
    }

    public Button getRefreshButton() {
        return refreshButton;
    }

    public Button getLoadButton() {
        return loadButton;
    }

    public Button getSaveButton() {
        return saveButton;
    }

    public Button getMeasurementsButton() {
        return measurementsButton;
    }

    public Button getConcurrencyButton() {
        return concurrencyButton;
    }

    public TextField getGenerationCountField() {
        return generationCountField;
    }

    public Button getGenerateButton() {
        return generateButton;
    }

    public Button getCancelGenerationButton() {
        return cancelGenerationButton;
    }

    public DatePicker getSearchDatePicker() {
        return searchDatePicker;
    }

    public Button getSearchDateButton() {
        return searchDateButton;
    }

    public Label getStatusLabel() {
        return statusLabel;
    }

    public ProgressBar getProgressBar() {
        return progressBar;
    }

    public TableColumn<MeetingRecords, String> getIdColumn() {
        return idColumn;
    }

    public TableColumn<MeetingRecords, String> getTypeColumn() {
        return typeColumn;
    }

    public TableColumn<MeetingRecords, String> getRoomColumn() {
        return roomColumn;
    }

    public TableColumn<MeetingRecords, String> getEmployeeColumn() {
        return employeeColumn;
    }

    public TableColumn<MeetingRecords, String> getPurposeColumn() {
        return purposeColumn;
    }

    public TableColumn<MeetingRecords, String> getParticipantsCountColumn() {
        return participantsCountColumn;
    }

    public TableColumn<MeetingRecords, String> getDateColumn() {
        return dateColumn;
    }

    public TableColumn<MeetingRecords, String> getStartColumn() {
        return startColumn;
    }

    public TableColumn<MeetingRecords, String> getEndColumn() {
        return endColumn;
    }

    public TableColumn<MeetingRecords, String> getExtraColumn() {
        return extraColumn;
    }
}
