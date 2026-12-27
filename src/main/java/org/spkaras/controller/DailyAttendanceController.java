package org.spkaras.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.beans.property.ReadOnlyStringWrapper;

import org.spkaras.model.AssessmentPeriod;
import org.spkaras.model.DailyAttendance;
import org.spkaras.model.Employee;

import org.spkaras.repository.AssessmentPeriodRepository;
import org.spkaras.repository.DailyAttendanceRepository;
import org.spkaras.repository.EmployeeRepository;
import org.spkaras.service.DataProcessingService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DailyAttendanceController extends VBox {

    private final EmployeeRepository employeeRepository =
            new EmployeeRepository();

    private final AssessmentPeriodRepository periodRepository =
            new AssessmentPeriodRepository();

    private final DailyAttendanceRepository attendanceRepository =
            new DailyAttendanceRepository();

    private final DataProcessingService processingService =
            new DataProcessingService();

    private final ComboBox<Employee> employeeCombo = new ComboBox<>();
    private final ComboBox<AssessmentPeriod> periodCombo = new ComboBox<>();
    private final ComboBox<String> statusCombo = new ComboBox<>();

    private final DatePicker datePicker = new DatePicker();

    private final Map<Integer, String> employeeNames = new HashMap<>();

    private final ObservableList<DailyAttendance> attendanceList =
            FXCollections.observableArrayList();

    private final ObservableList<DataProcessingService.AttendanceSummaryRow> recapList =
            FXCollections.observableArrayList();

    private final TableView<DailyAttendance> table = new TableView<>();
    private final TableView<DataProcessingService.AttendanceSummaryRow> recapTable = new TableView<>();

    public DailyAttendanceController() {
        setSpacing(14);
        setPadding(new Insets(20));
        getStyleClass().add("view-panel");

        Label title = new Label("Pengelolaan Absensi Harian & Rekap C1");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label("Kode kehadiran: H (Hadir), T (Terlambat), I (Izin), S (Sakit), TH (Tidak Hadir). Rumus C1 = (H + T) ÷ Hari Kerja.");
        subtitle.getStyleClass().add("section-subtitle");

        configureComboBoxes();
        createTable();
        createRecapTable();

        HBox employeeRow = new HBox(
                10,
                new Label("Pegawai:"),
                employeeCombo,
                new Label("Periode:"),
                periodCombo
        );
        employeeRow.setAlignment(Pos.CENTER_LEFT);

        HBox attendanceRow = new HBox(
                10,
                new Label("Tanggal:"),
                datePicker,
                new Label("Status:"),
                statusCombo
        );
        attendanceRow.setAlignment(Pos.CENTER_LEFT);

        Button saveButton = new Button("Simpan");
        saveButton.getStyleClass().add("btn-primary");

        Button syncRefreshButton = new Button("Sinkronkan & Refresh");
        syncRefreshButton.getStyleClass().add("btn-teal");

        Button clearButton = new Button("Bersihkan");

        Button deleteButton = new Button("Hapus");
        deleteButton.getStyleClass().add("btn-danger");

        saveButton.setOnAction(e -> saveAttendance());
        syncRefreshButton.setOnAction(e -> syncRecap());
        clearButton.setOnAction(e -> clearForm());
        deleteButton.setOnAction(e -> deleteAttendance());

        HBox buttons = new HBox(
                10,
                saveButton,
                syncRefreshButton,
                clearButton,
                deleteButton
        );

        TabPane tabs = new TabPane();
        Tab dailyTab = new Tab("Detail Absensi Harian", table);
        dailyTab.setClosable(false);
        Tab recapTab = new Tab("Rekap Absensi & Nilai C1", recapTable);
        recapTab.setClosable(false);
        tabs.getTabs().addAll(dailyTab, recapTab);
        VBox.setVgrow(tabs, javafx.scene.layout.Priority.ALWAYS);

        table.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                employeeCombo.getItems().stream()
                        .filter(emp -> emp.getId() == n.getEmployeeId())
                        .findFirst()
                        .ifPresent(employeeCombo::setValue);
                datePicker.setValue(n.getAttendanceDate());
                statusCombo.setValue(n.getAttendanceStatus());
            }
        });

        getChildren().addAll(
                new VBox(4, title, subtitle),
                employeeRow,
                attendanceRow,
                buttons,
                tabs
        );

        loadEmployees();
        loadPeriods();
        loadAttendance();

        periodCombo.setOnAction(e -> loadAttendance());
    }

    private void createRecapTable() {
        TableColumn<DataProcessingService.AttendanceSummaryRow, String> codeCol = new TableColumn<>("Kode");
        codeCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().code()));
        codeCol.setMaxWidth(70);

        TableColumn<DataProcessingService.AttendanceSummaryRow, String> nameCol = new TableColumn<>("Nama Pegawai");
        nameCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().name()));

        TableColumn<DataProcessingService.AttendanceSummaryRow, String> hCol = new TableColumn<>("H");
        hCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().hadir())));
        hCol.setMaxWidth(55);

        TableColumn<DataProcessingService.AttendanceSummaryRow, String> tCol = new TableColumn<>("T");
        tCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().terlambat())));
        tCol.setMaxWidth(55);

        TableColumn<DataProcessingService.AttendanceSummaryRow, String> iCol = new TableColumn<>("I");
        iCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().izin())));
        iCol.setMaxWidth(55);

        TableColumn<DataProcessingService.AttendanceSummaryRow, String> sCol = new TableColumn<>("S");
        sCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().sakit())));
        sCol.setMaxWidth(55);

        TableColumn<DataProcessingService.AttendanceSummaryRow, String> thCol = new TableColumn<>("TH");
        thCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().tidakHadir())));
        thCol.setMaxWidth(55);

        TableColumn<DataProcessingService.AttendanceSummaryRow, String> htCol = new TableColumn<>("Hadir (H+T)");
        htCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().totalHadir())));
        htCol.setMaxWidth(95);

        TableColumn<DataProcessingService.AttendanceSummaryRow, String> wdCol = new TableColumn<>("Hari Kerja");
        wdCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().workingDays())));
        wdCol.setMaxWidth(85);

        TableColumn<DataProcessingService.AttendanceSummaryRow, String> c1Col = new TableColumn<>("Nilai C1");
        c1Col.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.format(Locale.US, "%.2f", c.getValue().nilaiC1())));
        c1Col.setMaxWidth(85);

        recapTable.getColumns().addAll(codeCol, nameCol, hCol, tCol, iCol, sCol, thCol, htCol, wdCol, c1Col);
        recapTable.setItems(recapList);
        recapTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private void syncRecap() {
        AssessmentPeriod period = periodCombo.getValue();
        if (period == null) {
            showAlert("Pilih periode terlebih dahulu.");
            return;
        }
        try {
            int count = processingService.syncAttendanceFromDaily(period.getId());
            loadAttendance();
            showAlert("Rekap absensi (C1) berhasil disinkronkan untuk " + count + " pegawai dan tabel diperbarui.");
        } catch (SQLException e) {
            showAlert("Gagal sinkronisasi rekap absensi: " + e.getMessage());
        }
    }
    private void deleteAttendance() {
        DailyAttendance selected = table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showAlert("Pilih data absensi yang ingin dihapus.");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Konfirmasi Hapus");
        confirmation.setHeaderText("Hapus Data Absensi?");
        confirmation.setContentText("Data absensi tanggal " +
                selected.getAttendanceDate() + " akan dihapus.");

        if (confirmation.showAndWait().orElse(ButtonType.CANCEL)
                == ButtonType.OK) {

            try {
                attendanceRepository.deleteById(selected.getId());
                loadAttendance();

                showAlert("Data absensi berhasil dihapus.");

            } catch (SQLException e) {
                showAlert("Gagal menghapus data: " + e.getMessage());
            }
        }
    }
    private void configureComboBoxes() {
        employeeCombo.setPrefWidth(180);
        periodCombo.setPrefWidth(180);

        employeeCombo.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(Employee employee) {
                if (employee == null) return "";
                return employee.getCode() + " - " + employee.getInitials();
            }

            @Override
            public Employee fromString(String value) {
                return null;
            }
        });

        periodCombo.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(AssessmentPeriod period) {
                return period == null ? "" : period.getPeriodName();
            }

            @Override
            public AssessmentPeriod fromString(String value) {
                return null;
            }
        });

        statusCombo.setItems(FXCollections.observableArrayList(
                "H", "T", "I", "S", "TH"
        ));
        statusCombo.setValue("H");

        statusCombo.setPrefWidth(120);
        datePicker.setValue(LocalDate.now());
    }

    private void createTable() {
        TableColumn<DailyAttendance, String> codeColumn =
                new TableColumn<>("Kode Pegawai");
        codeColumn.setCellValueFactory(cellData -> {
            int employeeId = cellData.getValue().getEmployeeId();

            Employee employee = employeeCombo.getItems().stream()
                    .filter(e -> e.getId() == employeeId)
                    .findFirst()
                    .orElse(null);

            return new ReadOnlyStringWrapper(
                    employee == null ? "-" : employee.getCode()
            );
        });

        TableColumn<DailyAttendance, String> nameColumn =
                new TableColumn<>("Nama Pegawai");
        nameColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        employeeNames.getOrDefault(
                                cellData.getValue().getEmployeeId(),
                                "-"
                        )
                )
        );

        TableColumn<DailyAttendance, LocalDate> dateColumn =
                new TableColumn<>("Tanggal");
        dateColumn.setCellValueFactory(
                new PropertyValueFactory<>("attendanceDate")
        );

        TableColumn<DailyAttendance, String> statusColumn =
                new TableColumn<>("Status Kehadiran");
        statusColumn.setCellValueFactory(
                new PropertyValueFactory<>("attendanceStatus")
        );

        table.getColumns().addAll(
                codeColumn,
                nameColumn,
                dateColumn,
                statusColumn
        );

        table.setItems(attendanceList);
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );
    }

    private void loadEmployees() {
        try {
            List<Employee> employees = employeeRepository.findAll();

            employeeNames.clear();

            for (Employee employee : employees) {
                employeeNames.put(
                        employee.getId(),
                        employee.getInitials()
                );
            }

            employeeCombo.setItems(
                    FXCollections.observableArrayList(employees)
            );

            table.refresh();

        } catch (SQLException e) {
            showAlert("Gagal memuat pegawai: " + e.getMessage());
        }
    }

    private void loadPeriods() {
        try {
            List<AssessmentPeriod> periods = periodRepository.findAll();

            periodCombo.setItems(
                    FXCollections.observableArrayList(periods)
            );

            if (!periods.isEmpty()) {
                periodCombo.getSelectionModel().selectFirst();
            }

        } catch (SQLException e) {
            showAlert("Gagal memuat periode: " + e.getMessage());
        }
    }

    private void loadAttendance() {
        try {
            AssessmentPeriod selectedPeriod = periodCombo.getValue();

            if (selectedPeriod == null) {
                attendanceList.clear();
                recapList.clear();
                return;
            }

            List<DailyAttendance> records =
                    attendanceRepository.findByPeriod(
                            selectedPeriod.getId()
                    );

            attendanceList.setAll(records);
            recapList.setAll(processingService.buildSnapshot(selectedPeriod.getId()).c1Rows());

        } catch (SQLException e) {
            showAlert("Gagal memuat absensi harian: " + e.getMessage());
        }
    }

    private void saveAttendance() {
        Employee employee = employeeCombo.getValue();
        AssessmentPeriod period = periodCombo.getValue();
        LocalDate date = datePicker.getValue();
        String status = statusCombo.getValue();

        if (employee == null || period == null) {
            showAlert("Pilih pegawai dan periode terlebih dahulu.");
            return;
        }

        if (date == null || status == null) {
            showAlert("Tanggal dan status kehadiran harus diisi.");
            return;
        }

        try {
            DailyAttendance record = new DailyAttendance(
                    employee.getId(),
                    period.getId(),
                    date,
                    status
            );

            List<DailyAttendance> existingRecords =
                    attendanceRepository.findByEmployeeAndPeriod(
                            employee.getId(),
                            period.getId()
                    );

            DailyAttendance existing = existingRecords.stream()
                    .filter(item -> item.getAttendanceDate().equals(date))
                    .findFirst()
                    .orElse(null);

            if (existing == null) {
                attendanceRepository.save(record);
            } else {
                attendanceRepository.update(record);
            }

            loadAttendance();
            clearForm();

            showAlert("Data absensi harian berhasil disimpan.");

        } catch (SQLException e) {
            showAlert("Gagal menyimpan data: " + e.getMessage());
        }
    }

    private void clearForm() {
        employeeCombo.getSelectionModel().clearSelection();
        datePicker.setValue(LocalDate.now());
        statusCombo.setValue("H");
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
