package org.spkaras.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import org.spkaras.model.*;
import org.spkaras.repository.*;

import java.sql.SQLException;
import java.util.List;

public class PerformanceAssessmentController extends VBox {

    private final EmployeeRepository employeeRepository =
            new EmployeeRepository();

    private final AssessmentPeriodRepository periodRepository =
            new AssessmentPeriodRepository();

    private final CriteriaRepository criteriaRepository =
            new CriteriaRepository();

    private final SubcriteriaRepository subcriteriaRepository =
            new SubcriteriaRepository();

    private final PerformanceAssessmentRepository assessmentRepository =
            new PerformanceAssessmentRepository();

    private final ComboBox<Employee> employeeCombo = new ComboBox<>();
    private final ComboBox<AssessmentPeriod> periodCombo = new ComboBox<>();
    private final ComboBox<Criteria> criteriaCombo = new ComboBox<>();
    private final ComboBox<Subcriteria> predicateCombo = new ComboBox<>();

    private final ObservableList<PerformanceAssessment> assessmentList =
            FXCollections.observableArrayList();

    private final TableView<PerformanceAssessment> table =
            new TableView<>();

    public PerformanceAssessmentController() {
        setSpacing(14);
        setPadding(new Insets(20));
        getStyleClass().add("view-panel");

        Label title = new Label("Penilaian Kedisiplinan (C3) & Kualitas Pelayanan (C4)");
        title.getStyleClass().add("section-title");

        configureComboBoxes();
        createTable();
        VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);

        HBox employeeRow = new HBox(10,
                new Label("Pegawai:"), employeeCombo,
                new Label("Periode:"), periodCombo
        );
        employeeRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        HBox assessmentRow = new HBox(10,
                new Label("Kriteria:"), criteriaCombo,
                new Label("Predikat:"), predicateCombo
        );
        assessmentRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Button saveButton = new Button("Simpan");
        saveButton.getStyleClass().add("btn-primary");
        Button deleteButton = new Button("Hapus");
        deleteButton.getStyleClass().add("btn-danger");
        Button refreshButton = new Button("Refresh");

        saveButton.setOnAction(e -> saveAssessment());
        deleteButton.setOnAction(e -> deleteAssessment());
        refreshButton.setOnAction(e -> loadAssessments());

        HBox buttons = new HBox(10, saveButton, deleteButton, refreshButton);

        Label hint = new Label("Pilih pola kedisiplinan (C3) atau predikat kualitas pelayanan (C4) per pegawai.");
        hint.getStyleClass().add("section-subtitle");

        criteriaCombo.setOnAction(e -> loadSubcriteria());
        periodCombo.setOnAction(e -> loadAssessments());

        table.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                employeeCombo.getItems().stream()
                        .filter(emp -> emp.getId() == n.getEmployeeId())
                        .findFirst()
                        .ifPresent(employeeCombo::setValue);
                criteriaCombo.getItems().stream()
                        .filter(c -> c.getId() == n.getCriteriaId())
                        .findFirst()
                        .ifPresent(c -> {
                            criteriaCombo.setValue(c);
                            loadSubcriteria();
                            predicateCombo.getItems().stream()
                                    .filter(sc -> sc.getLabel().equalsIgnoreCase(n.getPredicate()))
                                    .findFirst()
                                    .ifPresent(predicateCombo::setValue);
                        });
            }
        });

        getChildren().addAll(
                new VBox(4, title, hint),
                employeeRow,
                assessmentRow,
                buttons,
                table
        );

        loadEmployees();
        loadPeriods();
        loadCriteria();
        loadAssessments();
    }

    private void configureComboBoxes() {
        employeeCombo.setPrefWidth(180);
        periodCombo.setPrefWidth(180);
        criteriaCombo.setPrefWidth(220);
        predicateCombo.setPrefWidth(180);

        employeeCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Employee employee) {
                return employee == null ? "" :
                        employee.getCode() + " - " + employee.getInitials();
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

        criteriaCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Criteria criteria) {
                return criteria == null ? "" :
                        criteria.getCode() + " - " + criteria.getName();
            }

            @Override
            public Criteria fromString(String value) {
                return null;
            }
        });

        predicateCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Subcriteria subcriteria) {
                return subcriteria == null ? "" :
                        subcriteria.getLabel();
            }

            @Override
            public Subcriteria fromString(String value) {
                return null;
            }
        });
    }


    private void createTable() {
        TableColumn<PerformanceAssessment, Integer> employeeIdColumn =
                new TableColumn<>("ID Pegawai");
        employeeIdColumn.setCellValueFactory(
                new PropertyValueFactory<>("employeeId")
        );

        TableColumn<PerformanceAssessment, String> employeeNameColumn =
                new TableColumn<>("Nama Pegawai");
        employeeNameColumn.setCellValueFactory(cell -> {
            int employeeId = cell.getValue().getEmployeeId();

            String name = employeeCombo.getItems().stream()
                    .filter(e -> e.getId() == employeeId)
                    .map(e -> e.getInitials())
                    .findFirst()
                    .orElse("-");

            return new javafx.beans.property.SimpleStringProperty(name);
        });

        TableColumn<PerformanceAssessment, Integer> criteriaIdColumn =
                new TableColumn<>("ID Kriteria");
        criteriaIdColumn.setCellValueFactory(
                new PropertyValueFactory<>("criteriaId")
        );

        TableColumn<PerformanceAssessment, String> criteriaNameColumn =
                new TableColumn<>("Kriteria");
        criteriaNameColumn.setCellValueFactory(cell -> {
            int criteriaId = cell.getValue().getCriteriaId();

            String name = criteriaCombo.getItems().stream()
                    .filter(c -> c.getId() == criteriaId)
                    .map(c -> c.getCode() + " - " + c.getName())
                    .findFirst()
                    .orElseGet(() -> {
                        try {
                            return criteriaRepository.findAll().stream()
                                    .filter(c -> c.getId() == criteriaId)
                                    .map(c -> c.getCode() + " - " + c.getName())
                                    .findFirst()
                                    .orElse("-");
                        } catch (SQLException e) {
                            return "-";
                        }
                    });

            return new javafx.beans.property.SimpleStringProperty(name);
        });

        TableColumn<PerformanceAssessment, String> predicateColumn =
                new TableColumn<>("Predikat");
        predicateColumn.setCellValueFactory(
                new PropertyValueFactory<>("predicate")
        );

        TableColumn<PerformanceAssessment, Double> valueColumn =
                new TableColumn<>("Nilai");
        valueColumn.setCellValueFactory(
                new PropertyValueFactory<>("numericValue")
        );

        table.getColumns().setAll(
                employeeIdColumn,
                employeeNameColumn,
                criteriaIdColumn,
                criteriaNameColumn,
                predicateColumn,
                valueColumn
        );

        table.setItems(assessmentList);
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );
    }

    private void loadEmployees() {
        try {
            employeeCombo.setItems(
                    FXCollections.observableArrayList(
                            employeeRepository.findAll()
                    )
            );
        } catch (SQLException e) {
            showAlert("Gagal memuat pegawai: " + e.getMessage());
        }
    }

    private void loadPeriods() {
        try {
            periodCombo.setItems(
                    FXCollections.observableArrayList(
                            periodRepository.findAll()
                    )
            );

            if (!periodCombo.getItems().isEmpty()) {
                periodCombo.getSelectionModel().selectFirst();
            }
        } catch (SQLException e) {
            showAlert("Gagal memuat periode: " + e.getMessage());
        }
    }
    private void loadCriteria() {
        try {
            List<Criteria> criteriaList =
                    criteriaRepository.findAll()
                            .stream()
                            .filter(c ->
                                    c.getCode().equals("C3")
                                            || c.getCode().equals("C4")
                            )
                            .toList();

            criteriaCombo.setItems(
                    FXCollections.observableArrayList(criteriaList)
            );

        } catch (SQLException e) {
            showAlert("Gagal memuat kriteria: " + e.getMessage());
        }
    }

    private void loadSubcriteria() {
        Criteria selectedCriteria = criteriaCombo.getValue();

        predicateCombo.getItems().clear();

        if (selectedCriteria == null) {
            return;
        }

        try {
            List<Subcriteria> subcriteriaList =
                    subcriteriaRepository.findByCriteriaId(
                            selectedCriteria.getId()
                    );

            predicateCombo.setItems(
                    FXCollections.observableArrayList(subcriteriaList)
            );

        } catch (SQLException e) {
            showAlert("Gagal memuat subkriteria: " + e.getMessage());
        }
    }

    private void loadAssessments() {
        try {
            AssessmentPeriod period = periodCombo.getValue();

            if (period == null) {
                assessmentList.clear();
                return;
            }

            List<Integer> allowedCriteriaIds = criteriaCombo.getItems().stream()
                    .map(Criteria::getId)
                    .toList();

            List<PerformanceAssessment> all =
                    assessmentRepository.findAll();

            assessmentList.setAll(
                    all.stream()
                            .filter(a ->
                                    a.getPeriodId() == period.getId()
                                            && allowedCriteriaIds.contains(a.getCriteriaId())
                            )
                            .toList()
            );

        } catch (SQLException e) {
            showAlert("Gagal memuat penilaian: " + e.getMessage());
        }
    }

    private void saveAssessment() {
        Employee employee = employeeCombo.getValue();
        AssessmentPeriod period = periodCombo.getValue();
        Criteria criteria = criteriaCombo.getValue();
        Subcriteria subcriteria = predicateCombo.getValue();

        if (employee == null || period == null
                || criteria == null || subcriteria == null) {
            showAlert("Lengkapi pilihan pegawai, periode, kriteria, dan predikat.");
            return;
        }

        try {
            PerformanceAssessment assessment =
                    new PerformanceAssessment(
                            0,
                            employee.getId(),
                            period.getId(),
                            criteria.getId(),
                            subcriteria.getLabel(),
                            subcriteria.getNumericValue()
                    );

            List<PerformanceAssessment> existing =
                    assessmentRepository.findByEmployeeAndPeriod(
                            employee.getId(),
                            period.getId()
                    );

            PerformanceAssessment existingAssessment =
                    existing.stream()
                            .filter(a ->
                                    a.getCriteriaId() == criteria.getId()
                            )
                            .findFirst()
                            .orElse(null);

            if (existingAssessment == null) {
                assessmentRepository.save(assessment);
            } else {
                assessmentRepository.update(assessment);
            }

            predicateCombo.getSelectionModel().clearSelection();
            loadAssessments();

            showAlert("Penilaian berhasil disimpan.");

        } catch (SQLException e) {
            showAlert("Gagal menyimpan penilaian: " + e.getMessage());
        }
    }

    private void deleteAssessment() {
        PerformanceAssessment selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Pilih data penilaian yang ingin dihapus.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setHeaderText("Hapus data penilaian terpilih?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                assessmentRepository.deleteById(selected.getId());
                loadAssessments();
                showAlert("Data penilaian berhasil dihapus.");
            } catch (SQLException e) {
                showAlert("Gagal menghapus penilaian: " + e.getMessage());
            }
        }
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
