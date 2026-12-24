package org.spkaras.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import javafx.beans.property.ReadOnlyStringWrapper;
import java.util.HashMap;
import java.util.Map;

import org.spkaras.model.AssessmentPeriod;
import org.spkaras.model.AttendanceRecord;
import org.spkaras.model.Employee;
import org.spkaras.repository.AssessmentPeriodRepository;
import org.spkaras.repository.AttendanceRepository;
import org.spkaras.repository.EmployeeRepository;

import java.sql.SQLException;
import java.util.List;

public class AttendanceController extends VBox {

    private final EmployeeRepository employeeRepository =
            new EmployeeRepository();

    private final AssessmentPeriodRepository periodRepository =
            new AssessmentPeriodRepository();

    private final AttendanceRepository attendanceRepository =
            new AttendanceRepository();

    private final ComboBox<Employee> employeeCombo = new ComboBox<>();
    private final ComboBox<AssessmentPeriod> periodCombo = new ComboBox<>();

    private final TextField presentField = new TextField();
    private final TextField sickField = new TextField();
    private final TextField permissionField = new TextField();
    private final TextField absentField = new TextField();
    private final TextField lateField = new TextField();
    private final Map<Integer, String> employeeNames = new HashMap<>();
    private final ObservableList<AttendanceRecord> attendanceList =
            FXCollections.observableArrayList();

    private final TableView<AttendanceRecord> table = new TableView<>();

    public AttendanceController() {
        setSpacing(14);
        setPadding(new Insets(20));
        getStyleClass().add("view-panel");

        Label title = new Label("Pengelolaan Data Kehadiran");
        title.getStyleClass().add("section-title");

        configureComboBoxes();
        configureFields();
        createTable();
        VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);

        HBox employeeRow = new HBox(10,
                new Label("Pegawai:"), employeeCombo,
                new Label("Periode:"), periodCombo
        );
        employeeRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        HBox attendanceRow = new HBox(10,
                new Label("Hadir:"), presentField,
                new Label("Sakit:"), sickField,
                new Label("Izin:"), permissionField
        );
        attendanceRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        HBox absenceRow = new HBox(10,
                new Label("Tidak Hadir:"), absentField,
                new Label("Terlambat:"), lateField
        );
        absenceRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Button saveButton = new Button("Simpan");
        saveButton.getStyleClass().add("btn-primary");
        Button refreshButton = new Button("Refresh");

        saveButton.setOnAction(e -> saveAttendance());
        refreshButton.setOnAction(e -> loadAttendance());

        HBox buttons = new HBox(10, saveButton, refreshButton);

        getChildren().addAll(
                title,
                employeeRow,
                attendanceRow,
                absenceRow,
                buttons,
                table
        );

        loadEmployees();
        loadPeriods();
        loadAttendance();

        periodCombo.setOnAction(e -> loadAttendance());
    }

    private void configureComboBoxes() {
        employeeCombo.setPrefWidth(180);
        periodCombo.setPrefWidth(180);

        employeeCombo.setConverter(new StringConverter<>() {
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

        periodCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(AssessmentPeriod period) {
                return period == null ? "" : period.getPeriodName();
            }

            @Override
            public AssessmentPeriod fromString(String value) {
                return null;
            }
        });
    }

    private void configureFields() {
        presentField.setPromptText("Hadir");
        sickField.setPromptText("Sakit");
        permissionField.setPromptText("Izin");
        absentField.setPromptText("Tidak hadir");
        lateField.setPromptText("Terlambat");

        presentField.setPrefWidth(75);
        sickField.setPrefWidth(75);
        permissionField.setPrefWidth(75);
        absentField.setPrefWidth(90);
        lateField.setPrefWidth(90);
    }
    private void createTable() {
        TableColumn<AttendanceRecord, Integer> employeeColumn =
                new TableColumn<>("ID Pegawai");
        employeeColumn.setCellValueFactory(
                new PropertyValueFactory<>("employeeId")
        );

        TableColumn<AttendanceRecord, String> nameColumn =
                new TableColumn<>("Nama Pegawai");
        nameColumn.setCellValueFactory(cellData -> {
            String name = employeeNames.getOrDefault(
                    cellData.getValue().getEmployeeId(),
                    "-"
            );
            return new ReadOnlyStringWrapper(name);
        });

        TableColumn<AttendanceRecord, Integer> periodColumn =
                new TableColumn<>("ID Periode");
        periodColumn.setCellValueFactory(
                new PropertyValueFactory<>("periodId")
        );

        TableColumn<AttendanceRecord, Integer> presentColumn =
                new TableColumn<>("Hadir");
        presentColumn.setCellValueFactory(
                new PropertyValueFactory<>("presentDays")
        );

        TableColumn<AttendanceRecord, Integer> sickColumn =
                new TableColumn<>("Sakit");
        sickColumn.setCellValueFactory(
                new PropertyValueFactory<>("sickDays")
        );

        TableColumn<AttendanceRecord, Integer> permissionColumn =
                new TableColumn<>("Izin");
        permissionColumn.setCellValueFactory(
                new PropertyValueFactory<>("permissionDays")
        );

        TableColumn<AttendanceRecord, Integer> absentColumn =
                new TableColumn<>("Tidak Hadir");
        absentColumn.setCellValueFactory(
                new PropertyValueFactory<>("absentDays")
        );

        TableColumn<AttendanceRecord, Integer> lateColumn =
                new TableColumn<>("Terlambat");
        lateColumn.setCellValueFactory(
                new PropertyValueFactory<>("lateCount")
        );

        table.getColumns().addAll(
                employeeColumn,
                nameColumn,
                periodColumn,
                presentColumn,
                sickColumn,
                permissionColumn,
                absentColumn,
                lateColumn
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
            AssessmentPeriod selectedPeriod =
                    periodCombo.getValue();

            if (selectedPeriod == null) {
                attendanceList.clear();
                return;
            }

            List<AttendanceRecord> records =
                    attendanceRepository.findAll();

            attendanceList.setAll(
                    records.stream()
                            .filter(record ->
                                    record.getPeriodId() == selectedPeriod.getId()
                            )
                            .toList()
            );

        } catch (SQLException e) {
            showAlert("Gagal memuat data kehadiran: " + e.getMessage());
        }
    }

    private void saveAttendance() {
        Employee employee = employeeCombo.getValue();
        AssessmentPeriod period = periodCombo.getValue();

        if (employee == null || period == null) {
            showAlert("Pilih pegawai dan periode terlebih dahulu.");
            return;
        }

        try {
            int present = Integer.parseInt(presentField.getText().trim());
            int sick = Integer.parseInt(sickField.getText().trim());
            int permission = Integer.parseInt(permissionField.getText().trim());
            int absent = Integer.parseInt(absentField.getText().trim());
            int late = Integer.parseInt(lateField.getText().trim());

            if (present < 0 || sick < 0 || permission < 0
                    || absent < 0 || late < 0) {
                showAlert("Semua nilai tidak boleh negatif.");
                return;
            }

            int totalDays = present + sick + permission + absent;

            if (totalDays != period.getWorkingDays()) {
                showAlert(
                        "Total hari kehadiran harus sama dengan "
                                + period.getWorkingDays() + " hari kerja."
                );
                return;
            }

            AttendanceRecord record = new AttendanceRecord(
                    0,
                    employee.getId(),
                    period.getId(),
                    present,
                    sick,
                    permission,
                    absent,
                    late
            );

            AttendanceRecord existing =
                    attendanceRepository.findByEmployeeAndPeriod(
                            employee.getId(),
                            period.getId()
                    );

            if (existing == null) {
                attendanceRepository.save(record);
            } else {
                attendanceRepository.update(record);
            }

            clearForm();
            loadAttendance();

            showAlert("Data kehadiran berhasil disimpan.");

        } catch (NumberFormatException e) {
            showAlert("Semua kolom harus diisi dengan angka.");
        } catch (SQLException e) {
            showAlert("Gagal menyimpan data: " + e.getMessage());
        }
    }

    private void clearForm() {
        presentField.clear();
        sickField.clear();
        permissionField.clear();
        absentField.clear();
        lateField.clear();
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
