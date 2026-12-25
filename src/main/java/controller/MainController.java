package controller;

import dataStructure.BookingTree;
import dataStructure.Node;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import model.*;
import view.MainView;
import view.PerformanceDialog;
import view.ConcurrencyDialog;
import StorageUtil.AppSettings;
import StorageUtil.Migration.MigrationV2ToV3;
import StorageUtil.CsvReader;
import StorageUtil.CsvWriter;
import StorageUtil.Serialization.Serializer;
import StorageUtil.Serialization.JsonSerializer;
import StorageUtil.Serialization.BinarySerializer;
import service.BookingGateway;
import api.ApiClient;

import java.io.File;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class MainController {

    private final MainView view;
    private final BookingGateway bookingService;
    private final ApiClient apiClient;
    private final Runnable bookingChangeListener = this::scheduleRefreshBookings;
    private volatile boolean disposed;

    private final Comparator<MeetingRecords> bookingComparator =
            Comparator.comparing(MeetingRecords::getDate)
                    .thenComparing(MeetingRecords::getStartTime)
                    .thenComparingInt(MeetingRecords::getRoom)
                    .thenComparingInt(MeetingRecords::getId);

    private BookingTree<MeetingRecords> bookingTree =
            new BookingTree<>(bookingComparator);

    private final ObservableList<MeetingRecords> bookings =
            FXCollections.observableArrayList();

    private final CsvReader csvReader = new CsvReader();
    private final CsvWriter csvWriter = new CsvWriter();
    private final Serializer jsonSerializer = new JsonSerializer();
    private final Serializer binarySerializer = new BinarySerializer();

    private final DataGenerator dataGenerator = new DataGenerator();
    private Task<BookingTree<MeetingRecords>> generationTask;

    public MainController(MainView view, BookingGateway bookingService, ApiClient apiClient) {
        this.view = view;
        this.bookingService = bookingService;
        this.apiClient = apiClient;
        this.bookingService.addChangeListener(bookingChangeListener);

        configureTable();
        configureButtons();
        try {
            refreshBookings();
            view.getStatusLabel().setText("Подключено к серверу. Записей: " + bookings.size());
        } catch (RuntimeException ex) {
            view.getStatusLabel().setText("Нет соединения с сервером");
            showError("Ошибка подключения", ex.getMessage());
        }
    }

    private void configureTable() {
        view.getIdColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        String.valueOf(cell.getValue().getId())
                )
        );

        view.getTypeColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        getRecordType(cell.getValue())
                )
        );

        view.getRoomColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        String.valueOf(cell.getValue().getRoom())
                )
        );

        view.getEmployeeColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        cell.getValue().getEmployee()
                )
        );

        view.getPurposeColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        cell.getValue().getPurpose()
                )
        );

        view.getParticipantsCountColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        String.valueOf(cell.getValue().getParticipantsCount())
                )
        );

        view.getDateColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        cell.getValue().getDate()
                                .format(MeetingRecords.DATE_FORMATTER)
                )
        );

        view.getStartColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        cell.getValue().getStartTime()
                                .format(MeetingRecords.TIME_FORMATTER)
                )
        );

        view.getEndColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        cell.getValue().getEndTime()
                                .format(MeetingRecords.TIME_FORMATTER)
                )
        );

        view.getExtraColumn().setCellValueFactory(
                cell -> new javafx.beans.property.SimpleStringProperty(
                        getExtraInfo(cell.getValue())
                )
        );

        view.getBookingsTable().setItems(bookings);
        view.getEditButton().setDisable(true);
        view.getDeleteButton().setDisable(true);

        view.getBookingsTable()
                .getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {
                    view.getEditButton().setDisable(
                            !(newValue instanceof Editable)
                    );

                    view.getDeleteButton().setDisable(newValue == null);
                });
    }

    private String getRecordType(MeetingRecords record) {
        if (record instanceof RegularBooking) {
            return "Регулярная";
        }

        if (record instanceof PastBooking) {
            return "Прошлая";
        }

        if (record instanceof Booking) {
            return "Обычная";
        }

        return "Неизвестно";
    }

    private String getExtraInfo(MeetingRecords record) {
        if (record instanceof RegularBooking regularBooking) {
            StringBuilder result = new StringBuilder();

            DayOfWeek[] weekdays = regularBooking.getWeekdays();

            for (int i = 0; i < weekdays.length; i++) {
                if (i > 0) {
                    result.append(", ");
                }

                result.append(switch (weekdays[i]) {
                    case MONDAY -> "Понедельник";
                    case TUESDAY -> "Вторник";
                    case WEDNESDAY -> "Среда";
                    case THURSDAY -> "Четверг";
                    case FRIDAY -> "Пятница";
                    case SATURDAY -> "Суббота";
                    case SUNDAY -> "Воскресенье";
                });
            }

            return result.toString();
        }

        return "—";
    }

    private void configureButtons() {
        view.getAddButton().setOnAction(event -> addBooking());
        view.getEditButton().setOnAction(event -> editBooking());
        view.getDeleteButton().setOnAction(event -> deleteSelected());
        view.getRefreshButton().setOnAction(event -> refreshFromService());
        view.getLoadButton().setOnAction(event -> loadFile());
        view.getSaveButton().setOnAction(event -> saveFile());
        view.getGenerateButton().setOnAction(event -> generateBookings());
        view.getCancelGenerationButton().setOnAction(event -> cancelGeneration());
        view.getSearchDateButton().setOnAction(event -> searchByDate());
        view.getMeasurementsButton().setOnAction(event -> showPerformanceMeasurements());
        view.getConcurrencyButton().setOnAction(event -> showConcurrencyDemonstration());
    }


    private void showPerformanceMeasurements() {
        Task<List<PerformanceBenchmark.Result>> task =
                new PerformanceBenchmark(bookingComparator).createTask();

        Window owner = view.getRoot().getScene() == null
                ? null
                : view.getRoot().getScene().getWindow();

        PerformanceDialog dialog = new PerformanceDialog(owner, task);
        dialog.show();

        Thread benchmarkThread = new Thread(
                task,
                "booking-performance-benchmark"
        );
        benchmarkThread.setDaemon(true);
        benchmarkThread.start();
    }

    private void showConcurrencyDemonstration() {
        Task<ConcurrencyBenchmark.Result> task =
                new ConcurrencyBenchmark().createTask();

        Window owner = view.getRoot().getScene() == null
                ? null
                : view.getRoot().getScene().getWindow();

        ConcurrencyDialog dialog = new ConcurrencyDialog(owner, task);
        dialog.show();

        Thread demonstrationThread = new Thread(
                task,
                "booking-concurrency-demonstration"
        );
        demonstrationThread.setDaemon(true);
        demonstrationThread.start();
    }

    private void searchByDate() {
        LocalDate date = view.getSearchDatePicker().getValue();

        if (date == null) {
            showError("Поиск", "Выберите дату для поиска");
            return;
        }

        Node<MeetingRecords> foundNode = findFirstByDate(
                bookingTree.getRootNode(),
                date
        );

        if (foundNode == null) {
            view.getTreePanel().highlightNode(bookingTree, null);
            view.getStatusLabel().setText(
                    "Бронирований на "
                            + date.format(MeetingRecords.DATE_FORMATTER)
                            + " не найдено"
            );
            return;
        }

        view.getTreePanel().highlightNode(bookingTree, foundNode);
        view.getStatusLabel().setText(
                "Найдено бронирование: ID "
                        + foundNode.getData().getId()
                        + ", "
                        + date.format(MeetingRecords.DATE_FORMATTER)
        );
    }

    private Node<MeetingRecords> findFirstByDate(
            Node<MeetingRecords> node,
            LocalDate date
    ) {
        if (node == null) {
            return null;
        }

        Node<MeetingRecords> foundInLeft = findFirstByDate(
                node.getLeft(),
                date
        );

        if (foundInLeft != null) {
            return foundInLeft;
        }

        if (node.getData().getDate().equals(date)) {
            return node;
        }

        return findFirstByDate(node.getRight(), date);
    }

    private void generateBookings() {
        int count;

        try {
            count = Integer.parseInt(
                    view.getGenerationCountField().getText().trim()
            );

            if (count <= 0 || count > 100000) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException ex) {
            showError(
                    "Ошибка ввода",
                    "Введите целое число от 1 до 100000"
            );
            return;
        }

        MeetingRecords[] existingRecords = bookingService.findAll();

        int maxId = 0;
        int maxRoom = 0;

        for (MeetingRecords booking : existingRecords) {
            maxId = Math.max(maxId, booking.getId());
            maxRoom = Math.max(maxRoom, booking.getRoom());
        }

        generationTask = dataGenerator.createGenerationTask(
                count,
                maxId + 1,
                maxRoom + 1,
                existingRecords,
                bookingComparator
        );

        setGenerationControlsDisabled(true);
        view.getCancelGenerationButton().setDisable(false);
        view.getProgressBar().setVisible(true);
        view.getProgressBar().setManaged(true);
        view.getProgressBar().progressProperty()
                .bind(generationTask.progressProperty());
        view.getStatusLabel().textProperty()
                .bind(generationTask.messageProperty());

        generationTask.setOnSucceeded(event -> {
            BookingTree<MeetingRecords> generatedTree = generationTask.getValue();
            finishGeneration();

            if (generatedTree == null) {
                view.getStatusLabel().setText("Генерация отменена");
                return;
            }

            try {
                bookingService.replaceAll(generatedTree.toArray());
                refreshBookings();
                printTreeDiagnostics();
                view.getStatusLabel().setText(
                        "Генерация завершена. Всего записей: "
                                + bookingService.findAll().length
                );
            } catch (RuntimeException ex) {
                showError("Ошибка генерации", ex.getMessage());
                view.getStatusLabel().setText("Не удалось сохранить сгенерированные записи");
            }
        });

        generationTask.setOnCancelled(event -> {
            finishGeneration();
            view.getStatusLabel().setText(
                    "Генерация отменена. Данные не изменены"
            );
        });

        generationTask.setOnFailed(event -> {
            Throwable exception = generationTask.getException();
            finishGeneration();
            showError(
                    "Ошибка генерации",
                    exception == null
                            ? "Неизвестная ошибка"
                            : exception.getMessage()
            );
            view.getStatusLabel().setText("Ошибка генерации");
        });

        Thread thread = new Thread(generationTask);
        thread.setDaemon(true);
        thread.start();
    }

    private void cancelGeneration() {
        if (generationTask != null && generationTask.isRunning()) {
            view.getCancelGenerationButton().setDisable(true);
            view.getStatusLabel().textProperty().unbind();
            view.getStatusLabel().setText("Отмена генерации...");
            generationTask.cancel(true);
        }
    }

    private void setGenerationControlsDisabled(boolean disabled) {
        view.getGenerateButton().setDisable(disabled);
        view.getGenerationCountField().setDisable(disabled);
        view.getAddButton().setDisable(disabled);
        view.getEditButton().setDisable(disabled);
        view.getDeleteButton().setDisable(disabled);
        view.getLoadButton().setDisable(disabled);
        view.getSaveButton().setDisable(disabled);
        view.getRefreshButton().setDisable(disabled);
    }

    private void finishGeneration() {
        view.getProgressBar().progressProperty().unbind();
        view.getStatusLabel().textProperty().unbind();
        view.getProgressBar().setProgress(0);
        view.getProgressBar().setVisible(false);
        view.getProgressBar().setManaged(false);
        setGenerationControlsDisabled(false);
        view.getCancelGenerationButton().setDisable(true);

        MeetingRecords selected = view.getBookingsTable()
                .getSelectionModel()
                .getSelectedItem();
        view.getEditButton().setDisable(!(selected instanceof Editable));
        view.getDeleteButton().setDisable(selected == null);
        generationTask = null;
    }

    private void printGenerationDiagnostics(MeetingRecords[] generated) {
        if (generated.length == 0 || generated[0] == null) {
            System.out.println("Диагностика генерации: нет записей");
            return;
        }

        MeetingRecords rootCandidate = generated[0];

        System.out.println();
        System.out.println("========== ДИАГНОСТИКА ГЕНЕРАЦИИ ==========");
        System.out.println("Первая запись станет корнем:");
        System.out.println(formatRecord(rootCandidate));
        System.out.println();

        for (int i = 1; i < generated.length; i++) {
            MeetingRecords record = generated[i];

            if (record == null) {
                System.out.println("Запись " + (i + 1) + ": null");
                continue;
            }

            int comparison = bookingComparator.compare(record, rootCandidate);
            String direction;

            if (comparison < 0) {
                direction = "LEFT";
            } else if (comparison > 0) {
                direction = "RIGHT";
            } else {
                direction = "EQUAL";
            }

            System.out.println(
                    "Запись " + (i + 1) + " | " + formatRecord(record)
                            + " | сравнение с корнем: " + comparison
                            + " | направление: " + direction
            );
        }

        System.out.println("===========================================");
        System.out.println();
    }

    private void printTreeDiagnostics() {
        Node<MeetingRecords> root = bookingTree.getRootNode();

        if (root == null) {
            System.out.println("Диагностика дерева: дерево пустое");
            return;
        }

        Node<MeetingRecords> left = root.getLeft();
        Node<MeetingRecords> right = root.getRight();

        System.out.println();
        System.out.println("========== ДИАГНОСТИКА ДЕРЕВА ==========");
        System.out.println("Корень: " + formatRecord(root.getData()));
        System.out.println("Всего узлов: " + bookingTree.getSize());
        System.out.println("Слева от корня: " + countNodes(left));
        System.out.println("Справа от корня: " + countNodes(right));
        System.out.println("Высота левой ветки: " + getHeight(left));
        System.out.println("Высота правой ветки: " + getHeight(right));
        System.out.println("========================================");
        System.out.println();
    }

    private int countNodes(Node<MeetingRecords> node) {
        if (node == null) {
            return 0;
        }

        return 1 + countNodes(node.getLeft()) + countNodes(node.getRight());
    }

    private int getHeight(Node<MeetingRecords> node) {
        if (node == null) {
            return 0;
        }

        return 1 + Math.max(
                getHeight(node.getLeft()),
                getHeight(node.getRight())
        );
    }

    private String formatRecord(MeetingRecords record) {
        return "ID=" + record.getId()
                + ", дата=" + record.getDate()
                + ", время=" + record.getStartTime()
                + ", комната=" + record.getRoom();
    }

    private boolean hasRoomConflict(
            MeetingRecords candidate,
            MeetingRecords excluded
    ) {
        Integer excludedId = excluded == null ? null : excluded.getId();
        return bookingService.hasRoomConflict(candidate, excludedId);
    }

    private void scheduleRefreshBookings() {
        if (disposed) {
            return;
        }

        Runnable refreshAction = () -> {
            if (!disposed) {
                try {
                    refreshBookings();
                } catch (RuntimeException ex) {
                    showError("Ошибка автоматического обновления", ex.getMessage());
                }
            }
        };

        if (Platform.isFxApplicationThread()) {
            refreshAction.run();
        } else {
            Platform.runLater(refreshAction);
        }
    }

    public void dispose() {
        disposed = true;
        bookingService.removeChangeListener(bookingChangeListener);
    }

    private void refreshBookings() {
        MeetingRecords[] records = bookingService.findAll();
        bookings.setAll(records);

        BookingTree<MeetingRecords> displayTree =
                new BookingTree<>(bookingComparator);

        for (MeetingRecords record : records) {
            displayTree.insert(record);
        }

        bookingTree = displayTree;
        view.getTreePanel().redraw(bookingTree);
    }

    private void refreshFromService() {
        try {
            refreshBookings();
            view.getStatusLabel().setText(
                    "Данные обновлены. Всего записей: " + bookings.size()
            );
        } catch (RuntimeException ex) {
            showError("Ошибка обновления", ex.getMessage());
            view.getStatusLabel().setText("Не удалось обновить данные");
        }
    }

    private void addBooking() {
        refreshBookings();

        BookingDialog bookingDialog = new BookingDialog(
                getWindow(),
                null,
                bookings,
                candidate -> hasRoomConflict(candidate, null)
        );

        bookingDialog.showAndWait().ifPresent(newBooking -> {
            try {
                bookingService.add(newBooking);
                refreshBookings();
                view.getStatusLabel().setText("Бронь добавлена");
            } catch (RuntimeException ex) {
                showError("Ошибка добавления", ex.getMessage());
                refreshBookings();
            }
        });
    }

    private void editBooking() {
        MeetingRecords selected = view.getBookingsTable()
                .getSelectionModel()
                .getSelectedItem();

        if (!(selected instanceof Editable)) {
            return;
        }

        MeetingRecords selectedRecord;

        try {
            selectedRecord = bookingService.findById(selected.getId());
        } catch (RuntimeException ex) {
            refreshBookings();
            showError("Ошибка редактирования", ex.getMessage());
            return;
        }

        BookingDialog bookingDialog = new BookingDialog(
                getWindow(),
                selectedRecord,
                bookings,
                candidate -> hasRoomConflict(candidate, selectedRecord)
        );

        MeetingRecords original = selectedRecord;
        bookingDialog.showAndWait().ifPresent(updatedBooking -> {
            try {
                bookingService.update(original.getId(), updatedBooking);
                refreshBookings();
                view.getStatusLabel().setText("Бронь изменена");
            } catch (RuntimeException ex) {
                showError("Ошибка редактирования", ex.getMessage());
                refreshBookings();
            }
        });
    }

    private void deleteSelected() {
        MeetingRecords selected = view.getBookingsTable()
                .getSelectionModel()
                .getSelectedItem();

        if (selected == null) {
            return;
        }

        try {
            bookingService.delete(selected.getId());
            refreshBookings();
            view.getStatusLabel().setText("Бронь удалена");
        } catch (RuntimeException ex) {
            refreshBookings();
            showError("Ошибка удаления", ex.getMessage());
        }
    }

    private void loadFile() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Выберите файл для загрузки");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv"),
                new FileChooser.ExtensionFilter("JSON (*.json)", "*.json"),
                new FileChooser.ExtensionFilter("Binary (*.bin)", "*.bin")
        );

        File file = fileChooser.showOpenDialog(getWindow());

        if (file != null) {
            startLoading(file, true);
        }
    }

    private void loadLastFile() {
        String lastFile = AppSettings.getLastFile();

        if (lastFile == null) {
            return;
        }

        File file = new File(lastFile);

        if (file.exists()) {
            startLoading(file, false);
        }
    }

    private static class LoadingResult {
        private final BookingTree<MeetingRecords> tree;
        private final int skipped;
        private LoadingResult(BookingTree<MeetingRecords> tree, int skipped) {
            this.tree = tree;
            this.skipped = skipped;
        }
    }

    private void startLoading(File file, boolean savePath) {
        view.getLoadButton().setDisable(true);
        view.getSaveButton().setDisable(true);
        view.getRefreshButton().setDisable(true);
        view.getAddButton().setDisable(true);
        view.getEditButton().setDisable(true);
        view.getDeleteButton().setDisable(true);
        view.getGenerateButton().setDisable(true);

        view.getProgressBar().setProgress(-1);
        view.getProgressBar().setVisible(true);
        view.getProgressBar().setManaged(true);
        view.getStatusLabel().setText("Проверка версии файла...");

        Task<Integer> versionTask = new Task<>() {
            @Override
            protected Integer call() throws IOException {
                String fileName = file.getName().toLowerCase();

                if (fileName.endsWith(".csv")) {
                    return csvReader.getFileVersion(file.getAbsolutePath());
                }
                if (fileName.endsWith(".json")) {
                    return jsonSerializer.getFileVersion(file.toPath());
                }
                if (fileName.endsWith(".bin")) {
                    return binarySerializer.getFileVersion(file.toPath());
                }

                throw new IOException(
                        "Неподдерживаемый формат файла. Используйте CSV, JSON или BIN."
                );
            }
        };

        versionTask.setOnSucceeded(event -> {
            view.getProgressBar().setProgress(0);
            view.getProgressBar().setVisible(false);
            view.getProgressBar().setManaged(false);

            int fileVersion = versionTask.getValue();

            if (fileVersion < 1) {
                restoreLoadingControls();
                showError(
                        "Неподдерживаемая версия файла",
                        "Версия файла должна быть не меньше 1. Обнаружена версия: "
                                + fileVersion
                );
                view.getStatusLabel().setText("Ошибка загрузки файла");
                return;
            }

            if (fileVersion > MigrationV2ToV3.TARGET_VERSION) {
                restoreLoadingControls();
                showError(
                        "Файл создан в более новой версии",
                        "Версия файла: " + fileVersion
                                + ". Текущая версия приложения поддерживает форматы до версии "
                                + MigrationV2ToV3.TARGET_VERSION + "."
                );
                view.getStatusLabel().setText("Версия файла не поддерживается");
                return;
            }

            if (fileVersion < MigrationV2ToV3.TARGET_VERSION) {
                Alert migrationAlert = new Alert(Alert.AlertType.CONFIRMATION);
                migrationAlert.setTitle("Миграция данных");
                migrationAlert.setHeaderText("Обнаружен файл старой версии");
                migrationAlert.setContentText(
                        "Файл версии " + fileVersion
                                + ". При загрузке данные будут автоматически преобразованы до версии "
                                + MigrationV2ToV3.TARGET_VERSION
                                + ". Исходный файл не изменится. Продолжить?"
                );
                migrationAlert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
                if (migrationAlert.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
                    restoreLoadingControls();
                    view.getStatusLabel().setText("Загрузка отменена");
                    return;
                }
            }

            startLoadingData(file, savePath, fileVersion);
        });

        versionTask.setOnFailed(event -> {
            view.getProgressBar().setProgress(0);
            view.getProgressBar().setVisible(false);
            view.getProgressBar().setManaged(false);
            restoreLoadingControls();

            Throwable exception = versionTask.getException();
            showError(
                    "Ошибка загрузки",
                    "Не удалось прочитать заголовок файла. Возможно, файл повреждён "
                            + "или имеет неподдерживаемый формат:\n"
                            + (exception == null
                            ? "Неизвестная ошибка"
                            : exception.getMessage())
            );
            view.getStatusLabel().setText("Ошибка загрузки файла");
        });

        Thread versionThread = new Thread(versionTask, "file-version-task");
        versionThread.setDaemon(true);
        versionThread.start();
    }

    private void startLoadingData(File file, boolean savePath, int fileVersion) {
        view.getProgressBar().setProgress(0);
        view.getProgressBar().setVisible(true);
        view.getProgressBar().setManaged(true);
        view.getStatusLabel().setText("Подготовка к загрузке...");

        Task<LoadingResult> task = new Task<>() {
            @Override
            protected LoadingResult call() throws IOException {
                updateProgress(-1, 1);
                updateMessage("Подсчёт строк файла...");

                MeetingRecords[] records;
                String fileName = file.getName().toLowerCase();

                if (fileName.endsWith(".csv")) {
                    records = csvReader.readFile(
                            file.getAbsolutePath(),
                            (processed, total) -> {
                                if (total > 0) {
                                    updateProgress(processed * 0.7, total);
                                }
                                updateMessage(
                                        "Чтение CSV: " + processed + " / " + total
                                );
                            }
                    );
                } else if (fileName.endsWith(".json")) {
                    updateMessage("Чтение JSON...");
                    records = jsonSerializer.deserialize(file.toPath());
                    updateProgress(0.7, 1);
                } else if (fileName.endsWith(".bin")) {
                    updateMessage("Чтение бинарного файла...");
                    records = binarySerializer.deserialize(file.toPath());
                    updateProgress(0.7, 1);
                } else {
                    throw new IOException(
                            "Неподдерживаемый формат файла. Используйте CSV, JSON или BIN."
                    );
                }

                updateMessage("Построение дерева...");

                BookingTree<MeetingRecords> loadedTree =
                        new BookingTree<>(bookingComparator);

                int skipped = 0;

                for (int i = 0; i < records.length; i++) {
                    if (!loadedTree.insert(records[i])) {
                        skipped++;
                    }

                    updateProgress(
                            0.7 + 0.3 * (i + 1) / Math.max(1, records.length),
                            1
                    );

                    if (i % 100 == 0 || i == records.length - 1) {
                        updateMessage(
                                "Построение дерева: "
                                        + (i + 1) + " / " + records.length
                        );
                    }
                }

                updateProgress(1, 1);
                updateMessage("Загрузка завершена");

                return new LoadingResult(loadedTree, skipped);
            }
        };

        view.getProgressBar().progressProperty().bind(task.progressProperty());
        view.getStatusLabel().textProperty().bind(task.messageProperty());

        task.setOnSucceeded(event -> {
            view.getProgressBar().progressProperty().unbind();
            view.getStatusLabel().textProperty().unbind();
            view.getProgressBar().setProgress(0);
            view.getProgressBar().setVisible(false);
            view.getProgressBar().setManaged(false);

            LoadingResult result = task.getValue();

            try {
                String extension = file.getName().toLowerCase();
                if (result.skipped == 0
                        && fileVersion == MigrationV2ToV3.TARGET_VERSION
                        && (extension.endsWith(".json") || extension.endsWith(".bin"))) {
                    String format = extension.endsWith(".json") ? "json" : "bin";
                    apiClient.importData(format, java.nio.file.Files.readAllBytes(file.toPath()));
                } else {
                    bookingService.replaceAll(result.tree.toArray());
                }
            } catch (IOException | RuntimeException ex) {
                restoreLoadingControls();
                showError("Ошибка загрузки", ex.getMessage());
                view.getStatusLabel().setText("Файл не загружен: данные конфликтуют с требованиями хранилища");
                return;
            }

            refreshBookings();

            if (savePath) {
                AppSettings.saveLastFile(file.getAbsolutePath());
            }

            view.getStatusLabel().setText("Файл загружен: " + file.getName());
            restoreLoadingControls();

            String[] errors = file.getName().toLowerCase().endsWith(".csv")
                    ? csvReader.getErrors()
                    : new String[0];
            if (errors.length > 0 || result.skipped > 0) {
                StringBuilder message = new StringBuilder();
                for (String error : errors) {
                    message.append(error).append("\n");
                }
                if (result.skipped > 0) {
                    message.append("Пропущено повторяющихся записей: ")
                            .append(result.skipped);
                }
                showError("Ошибки при загрузке", message.toString());
            }
        });

        task.setOnFailed(event -> {
            view.getProgressBar().progressProperty().unbind();
            view.getStatusLabel().textProperty().unbind();
            view.getProgressBar().setProgress(0);
            view.getProgressBar().setVisible(false);
            view.getProgressBar().setManaged(false);
            restoreLoadingControls();

            Throwable exception = task.getException();
            showError(
                    "Ошибка загрузки",
                    "Не удалось загрузить файл:\\n"
                            + (exception == null
                            ? "Неизвестная ошибка"
                            : exception.getMessage())
            );
            view.getStatusLabel().setText("Ошибка загрузки файла");
        });

        Thread thread = new Thread(task, "file-loading-task");
        thread.setDaemon(true);
        thread.start();
    }

    private void restoreLoadingControls() {
        view.getLoadButton().setDisable(false);
        view.getSaveButton().setDisable(false);
        view.getRefreshButton().setDisable(false);
        view.getAddButton().setDisable(false);
        view.getGenerateButton().setDisable(false);

        MeetingRecords selected = view.getBookingsTable()
                .getSelectionModel().getSelectedItem();
        view.getEditButton().setDisable(!(selected instanceof Editable));
        view.getDeleteButton().setDisable(selected == null);
    }

    private void saveFile() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Экспорт данных");

        FileChooser.ExtensionFilter csvFilter =
                new FileChooser.ExtensionFilter("CSV (*.csv)", "*.csv");
        FileChooser.ExtensionFilter jsonFilter =
                new FileChooser.ExtensionFilter("JSON (*.json)", "*.json");
        FileChooser.ExtensionFilter binaryFilter =
                new FileChooser.ExtensionFilter("Binary (*.bin)", "*.bin");

        fileChooser.getExtensionFilters().addAll(csvFilter, jsonFilter, binaryFilter);
        fileChooser.setSelectedExtensionFilter(csvFilter);

        File file = fileChooser.showSaveDialog(getWindow());
        if (file == null) {
            return;
        }

        FileChooser.ExtensionFilter selectedFilter = fileChooser.getSelectedExtensionFilter();
        String extension = selectedFilter == jsonFilter
                ? ".json"
                : selectedFilter == binaryFilter ? ".bin" : ".csv";

        if (!file.getName().toLowerCase().endsWith(extension)) {
            file = new File(file.getAbsolutePath() + extension);
        }

        ChoiceDialog<Integer> versionDialog = new ChoiceDialog<>(
                MigrationV2ToV3.TARGET_VERSION,
                1,
                2,
                MigrationV2ToV3.TARGET_VERSION
        );
        versionDialog.setTitle("Версия формата");
        versionDialog.setHeaderText("Выберите версию сохраняемого файла");
        versionDialog.setContentText("Версия:");
        var selectedVersion = versionDialog.showAndWait();
        if (selectedVersion.isEmpty()) {
            return;
        }

        int version = selectedVersion.get();
        if (version < MigrationV2ToV3.TARGET_VERSION) {
            Alert downgradeAlert = new Alert(Alert.AlertType.WARNING);
            downgradeAlert.setTitle("Возможная потеря данных");
            downgradeAlert.setHeaderText("Экспорт в старую версию формата");

            if (version == 1) {
                downgradeAlert.setContentText(
                        "При экспорте в версию 1 будут потеряны поля «Цель бронирования» "
                                + "и «Число посетителей» у всех записей. "
                                + "Восстановить эти значения из такого файла будет невозможно. "
                                + "Продолжить экспорт?"
                );
            } else {
                downgradeAlert.setContentText(
                        "При экспорте в версию 2 будет потеряно поле «Число посетителей» "
                                + "у всех записей. После повторной загрузки для него будет "
                                + "установлено значение по умолчанию: 1. Продолжить экспорт?"
                );
            }

            downgradeAlert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
            if (downgradeAlert.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
                view.getStatusLabel().setText("Экспорт отменён");
                return;
            }
        }

        try {
            MeetingRecords[] records = bookingService.findAll();
            if (extension.equals(".csv")) {
                csvWriter.writeFile(file.getAbsolutePath(), records, version);
            } else {
                byte[] content = apiClient.exportData(extension.substring(1), version);
                java.nio.file.Files.write(file.toPath(), content);
            }

            AppSettings.saveLastFile(file.getAbsolutePath());
            view.getStatusLabel().setText(
                    "Файл сохранён: " + file.getName() + " (версия " + version + ")"
            );
        } catch (IOException | RuntimeException ex) {
            showError("Ошибка экспорта", "Не удалось получить данные с сервера или сохранить файл:\n" + ex.getMessage());
        }
    }

    private Window getWindow() {
        return view.getRoot().getScene().getWindow();
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
