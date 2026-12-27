package org.spkaras.controller;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import org.spkaras.model.*;
import org.spkaras.repository.*;
import org.spkaras.service.DataProcessingService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public class TeamworkController extends VBox {

    private final AssessmentPeriodRepository periodRepository = new AssessmentPeriodRepository();
    private final EmployeeRepository employeeRepository = new EmployeeRepository();
    private final TeamworkEventRepository eventRepository = new TeamworkEventRepository();
    private final TeamworkAttendanceRepository attendanceRepository = new TeamworkAttendanceRepository();
    private final DataProcessingService processingService = new DataProcessingService();

    private final ComboBox<AssessmentPeriod> periodCombo = new ComboBox<>();

    // Tab Kegiatan
    private final TextField eventCodeField = new TextField();
    private final TextField eventNameField = new TextField();
    private final DatePicker eventDatePicker = new DatePicker(LocalDate.now());
    private final ObservableList<TeamworkEvent> eventList = FXCollections.observableArrayList();
    private final TableView<TeamworkEvent> eventTable = new TableView<>();
    private TeamworkEvent selectedEvent;

    // Kehadiran Kegiatan
    private final ComboBox<TeamworkEvent> attendanceEventCombo = new ComboBox<>();
    private final ComboBox<Employee> attendanceEmployeeCombo = new ComboBox<>();
    private final ComboBox<String> attendanceStatusCombo = new ComboBox<>(
            FXCollections.observableArrayList("Hadir", "Tidak Hadir")
    );
    private final ObservableList<TeamworkAttendance> attendanceList = FXCollections.observableArrayList();
    private final TableView<TeamworkAttendance> attendanceTable = new TableView<>();

    // Rekap Nilai C5
    private final ObservableList<DataProcessingService.TeamworkSummaryRow> summaryList =
            FXCollections.observableArrayList();
    private final TableView<DataProcessingService.TeamworkSummaryRow> summaryTable = new TableView<>();

    private final Map<Integer, String> employeeLabels = new HashMap<>();
    private final Map<Integer, String> eventLabels = new HashMap<>();

    public TeamworkController() {
        setSpacing(14);
        setPadding(new Insets(20));
        getStyleClass().add("view-panel");

        Label title = new Label("Kerja Sama Tim & Kegiatan Sosial (C5)");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label("Kelola kegiatan kerja sama tim dan kehadiran pegawai. Nilai C5 dihitung otomatis dari jumlah hadir.");
        subtitle.getStyleClass().add("section-subtitle");

        periodCombo.setPrefWidth(220);
        periodCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(AssessmentPeriod p) {
                return p == null ? "" : p.getPeriodName();
            }

            @Override
            public AssessmentPeriod fromString(String s) {
                return null;
            }
        });

        Button syncRefreshButton = new Button("Sinkronkan & Refresh");
        syncRefreshButton.getStyleClass().add("btn-teal");
        syncRefreshButton.setOnAction(e -> syncToC5());

        HBox topControls = new HBox(10, new Label("Periode:"), periodCombo, syncRefreshButton);
        topControls.setAlignment(Pos.CENTER_LEFT);

        TabPane tabs = new TabPane();
        Tab eventTab = new Tab("1. Master Kegiatan", createEventPane());
        eventTab.setClosable(false);
        Tab attendanceTab = new Tab("2. Kehadiran Pegawai", createAttendancePane());
        attendanceTab.setClosable(false);
        Tab summaryTab = new Tab("3. Rekap Nilai C5", createSummaryPane());
        summaryTab.setClosable(false);

        tabs.getTabs().addAll(eventTab, attendanceTab, summaryTab);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        getChildren().addAll(new VBox(4, title, subtitle), topControls, tabs);

        loadMasterData();
        refreshAll();

        periodCombo.setOnAction(e -> refreshAll());
    }

    private VBox createEventPane() {
        eventCodeField.setPromptText("Contoh: EV1");
        eventCodeField.setPrefWidth(100);
        eventNameField.setPromptText("Nama kegiatan sosial");
        eventNameField.setPrefWidth(260);
        eventDatePicker.setPrefWidth(150);

        Button saveBtn = new Button("Simpan");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> saveEvent());

        Button updateBtn = new Button("Ubah");
        updateBtn.setOnAction(e -> updateEvent());

        Button deleteBtn = new Button("Hapus");
        deleteBtn.getStyleClass().add("btn-danger");
        deleteBtn.setOnAction(e -> deleteEvent());

        Button clearBtn = new Button("Bersihkan");
        clearBtn.setOnAction(e -> clearEventForm());

        HBox form = new HBox(10,
                new Label("Kode:"), eventCodeField,
                new Label("Nama Kegiatan:"), eventNameField,
                new Label("Tanggal:"), eventDatePicker
        );
        form.setAlignment(Pos.CENTER_LEFT);

        HBox buttons = new HBox(10, saveBtn, updateBtn, deleteBtn, clearBtn);

        TableColumn<TeamworkEvent, String> codeCol = new TableColumn<>("Kode");
        codeCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getEventCode()));
        codeCol.setMaxWidth(90);

        TableColumn<TeamworkEvent, String> nameCol = new TableColumn<>("Nama Kegiatan");
        nameCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getEventName()));

        TableColumn<TeamworkEvent, String> dateCol = new TableColumn<>("Tanggal");
        dateCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().getEventDate() == null ? "-" : c.getValue().getEventDate().toString()
        ));
        dateCol.setMaxWidth(150);

        eventTable.getColumns().addAll(codeCol, nameCol, dateCol);
        eventTable.setItems(eventList);
        eventTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        eventTable.setPlaceholder(new Label("Belum ada kegiatan pada periode ini."));

        eventTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            selectedEvent = n;
            if (n != null) {
                eventCodeField.setText(n.getEventCode());
                eventNameField.setText(n.getEventName());
                eventDatePicker.setValue(n.getEventDate());
            }
        });

        VBox box = new VBox(12, form, buttons, eventTable);
        box.setPadding(new Insets(12));
        VBox.setVgrow(eventTable, Priority.ALWAYS);
        return box;
    }

    private VBox createAttendancePane() {
        attendanceEventCombo.setPrefWidth(260);
        attendanceEventCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(TeamworkEvent e) {
                return e == null ? "" : e.getEventCode() + " - " + e.getEventName();
            }

            @Override
            public TeamworkEvent fromString(String s) {
                return null;
            }
        });
        attendanceEventCombo.setOnAction(e -> loadAttendanceList());

        attendanceEmployeeCombo.setPrefWidth(240);
        attendanceEmployeeCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Employee e) {
                return e == null ? "" : e.getCode() + " - " + e.getInitials();
            }

            @Override
            public Employee fromString(String s) {
                return null;
            }
        });

        attendanceStatusCombo.setValue("Hadir");
        attendanceStatusCombo.setPrefWidth(130);

        Button saveBtn = new Button("Simpan & Sinkron C5");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> saveAttendance());

        HBox form = new HBox(10,
                new Label("Kegiatan:"), attendanceEventCombo,
                new Label("Pegawai:"), attendanceEmployeeCombo,
                new Label("Status:"), attendanceStatusCombo,
                saveBtn
        );
        form.setAlignment(Pos.CENTER_LEFT);

        TableColumn<TeamworkAttendance, String> eventCol = new TableColumn<>("Kegiatan");
        eventCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                eventLabels.getOrDefault(c.getValue().getEventId(), "-")
        ));

        TableColumn<TeamworkAttendance, String> empCol = new TableColumn<>("Pegawai");
        empCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                employeeLabels.getOrDefault(c.getValue().getEmployeeId(), "-")
        ));

        TableColumn<TeamworkAttendance, String> statusCol = new TableColumn<>("Status Kehadiran");
        statusCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getAttendanceStatus()));
        statusCol.setMaxWidth(150);

        attendanceTable.getColumns().addAll(eventCol, empCol, statusCol);
        attendanceTable.setItems(attendanceList);
        attendanceTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        attendanceTable.setPlaceholder(new Label("Belum ada data kehadiran kegiatan."));

        VBox box = new VBox(12, form, attendanceTable);
        box.setPadding(new Insets(12));
        VBox.setVgrow(attendanceTable, Priority.ALWAYS);
        return box;
    }

    private VBox createSummaryPane() {
        TableColumn<DataProcessingService.TeamworkSummaryRow, String> codeCol = new TableColumn<>("Kode");
        codeCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().code()));
        codeCol.setMaxWidth(80);

        TableColumn<DataProcessingService.TeamworkSummaryRow, String> nameCol = new TableColumn<>("Nama Pegawai");
        nameCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().name()));

        TableColumn<DataProcessingService.TeamworkSummaryRow, String> countCol = new TableColumn<>("Jumlah Hadir");
        countCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().totalPresent() + " / " + c.getValue().totalEvents()
        ));
        countCol.setMaxWidth(130);

        TableColumn<DataProcessingService.TeamworkSummaryRow, String> labelCol = new TableColumn<>("Sub-Kriteria");
        labelCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().label()));

        TableColumn<DataProcessingService.TeamworkSummaryRow, String> valCol = new TableColumn<>("Nilai C5");
        valCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().nilaiC5() == 0 ? "-" : String.format(Locale.US, "%.0f", c.getValue().nilaiC5())
        ));
        valCol.setMaxWidth(100);

        summaryTable.getColumns().addAll(codeCol, nameCol, countCol, labelCol, valCol);
        summaryTable.setItems(summaryList);
        summaryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        summaryTable.setPlaceholder(new Label("Belum ada rekap kerja sama tim."));

        VBox box = new VBox(12, summaryTable);
        box.setPadding(new Insets(12));
        VBox.setVgrow(summaryTable, Priority.ALWAYS);
        return box;
    }

    private void loadMasterData() {
        try {
            List<AssessmentPeriod> periods = periodRepository.findAll();
            periodCombo.setItems(FXCollections.observableArrayList(periods));
            if (!periods.isEmpty()) {
                periodCombo.getSelectionModel().selectFirst();
            }

            List<Employee> employees = employeeRepository.findAll();
            employeeLabels.clear();
            for (Employee e : employees) {
                employeeLabels.put(e.getId(), e.getCode() + " - " + e.getInitials());
            }
            attendanceEmployeeCombo.setItems(FXCollections.observableArrayList(employees));
            if (!employees.isEmpty()) {
                attendanceEmployeeCombo.getSelectionModel().selectFirst();
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal memuat data master: " + e.getMessage());
        }
    }

    private void refreshAll() {
        AssessmentPeriod period = periodCombo.getValue();
        if (period == null) {
            eventList.clear();
            attendanceList.clear();
            summaryList.clear();
            return;
        }
        try {
            List<TeamworkEvent> events = eventRepository.findByPeriod(period.getId());
            eventLabels.clear();
            for (TeamworkEvent ev : events) {
                eventLabels.put(ev.getId(), ev.getEventCode() + " - " + ev.getEventName());
            }
            eventList.setAll(events);

            TeamworkEvent prev = attendanceEventCombo.getValue();
            attendanceEventCombo.setItems(FXCollections.observableArrayList(events));
            if (prev != null) {
                events.stream().filter(ev -> ev.getId() == prev.getId()).findFirst()
                        .ifPresent(attendanceEventCombo::setValue);
            } else if (!events.isEmpty()) {
                attendanceEventCombo.getSelectionModel().selectFirst();
            }

            loadAttendanceList();
            summaryList.setAll(processingService.buildSnapshot(period.getId()).c5Rows());
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal memuat data kerja sama tim: " + e.getMessage());
        }
    }

    private void loadAttendanceList() {
        TeamworkEvent event = attendanceEventCombo.getValue();
        AssessmentPeriod period = periodCombo.getValue();
        if (period == null) {
            attendanceList.clear();
            return;
        }
        try {
            if (event != null) {
                attendanceList.setAll(attendanceRepository.findByEvent(event.getId()));
            } else {
                attendanceList.setAll(attendanceRepository.findByPeriod(period.getId()));
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal memuat kehadiran kegiatan: " + e.getMessage());
        }
    }

    private void saveEvent() {
        AssessmentPeriod period = periodCombo.getValue();
        String code = eventCodeField.getText().trim();
        String name = eventNameField.getText().trim();
        LocalDate date = eventDatePicker.getValue();

        if (period == null || code.isEmpty() || name.isEmpty() || date == null) {
            showAlert(Alert.AlertType.WARNING, "Lengkapi periode, kode, nama kegiatan, dan tanggal.");
            return;
        }
        try {
            eventRepository.save(new TeamworkEvent(period.getId(), code, name, date));
            clearEventForm();
            refreshAll();
            showAlert(Alert.AlertType.INFORMATION, "Kegiatan berhasil ditambahkan.");
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal menyimpan kegiatan: " + e.getMessage());
        }
    }

    private void updateEvent() {
        if (selectedEvent == null) {
            showAlert(Alert.AlertType.WARNING, "Pilih kegiatan yang ingin diubah.");
            return;
        }
        String code = eventCodeField.getText().trim();
        String name = eventNameField.getText().trim();
        LocalDate date = eventDatePicker.getValue();
        if (code.isEmpty() || name.isEmpty() || date == null) {
            showAlert(Alert.AlertType.WARNING, "Lengkapi kode, nama kegiatan, dan tanggal.");
            return;
        }
        try {
            eventRepository.update(new TeamworkEvent(
                    selectedEvent.getId(), selectedEvent.getPeriodId(), code, name, date
            ));
            clearEventForm();
            refreshAll();
            showAlert(Alert.AlertType.INFORMATION, "Kegiatan berhasil diperbarui.");
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal memperbarui kegiatan: " + e.getMessage());
        }
    }

    private void deleteEvent() {
        if (selectedEvent == null) {
            showAlert(Alert.AlertType.WARNING, "Pilih kegiatan yang ingin dihapus.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setHeaderText("Hapus kegiatan " + selectedEvent.getEventName() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                eventRepository.delete(selectedEvent.getId());
                clearEventForm();
                refreshAll();
                showAlert(Alert.AlertType.INFORMATION, "Kegiatan berhasil dihapus.");
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR,
                        "Gagal menghapus kegiatan (pastikan belum ada absensi terhubung): " + e.getMessage());
            }
        }
    }

    private void clearEventForm() {
        eventCodeField.clear();
        eventNameField.clear();
        eventDatePicker.setValue(LocalDate.now());
        selectedEvent = null;
        eventTable.getSelectionModel().clearSelection();
    }

    private void saveAttendance() {
        AssessmentPeriod period = periodCombo.getValue();
        TeamworkEvent event = attendanceEventCombo.getValue();
        Employee employee = attendanceEmployeeCombo.getValue();
        String status = attendanceStatusCombo.getValue();

        if (period == null || event == null || employee == null || status == null) {
            showAlert(Alert.AlertType.WARNING, "Pilih kegiatan, pegawai, dan status kehadiran.");
            return;
        }
        try {
            attendanceRepository.upsert(new TeamworkAttendance(employee.getId(), event.getId(), status));
            processingService.syncTeamworkToC5(period.getId());
            refreshAll();
            showAlert(Alert.AlertType.INFORMATION,
                    "Kehadiran " + employee.getCode() + " disimpan dan nilai C5 disinkronkan.");
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal menyimpan kehadiran kegiatan: " + e.getMessage());
        }
    }

    private void syncToC5() {
        AssessmentPeriod period = periodCombo.getValue();
        if (period == null) {
            showAlert(Alert.AlertType.WARNING, "Pilih periode terlebih dahulu.");
            return;
        }
        try {
            int count = processingService.syncTeamworkToC5(period.getId());
            refreshAll();
            showAlert(Alert.AlertType.INFORMATION,
                    "Berhasil menyinkronkan nilai C5 untuk " + count + " pegawai dan memperbarui tabel.");
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal sinkronisasi C5: " + e.getMessage());
        }
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
