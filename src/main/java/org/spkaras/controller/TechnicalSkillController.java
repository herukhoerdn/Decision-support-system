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
import java.util.*;

public class TechnicalSkillController extends VBox {

    private final EmployeeRepository employeeRepository = new EmployeeRepository();
    private final AssessmentPeriodRepository periodRepository = new AssessmentPeriodRepository();
    private final CriteriaRepository criteriaRepository = new CriteriaRepository();
    private final TechnicalSkillAssessmentRepository technicalRepository = new TechnicalSkillAssessmentRepository();
    private final DataProcessingService processingService = new DataProcessingService();

    private final ComboBox<AssessmentPeriod> periodCombo = new ComboBox<>();
    private final ComboBox<Employee> employeeCombo = new ComboBox<>();
    private final Map<String, ComboBox<String>> aspectCombos = new LinkedHashMap<>();

    private final ObservableList<DataProcessingService.TechnicalSummaryRow> summaryRows =
            FXCollections.observableArrayList();
    private final TableView<DataProcessingService.TechnicalSummaryRow> summaryTable = new TableView<>();

    private final ObservableList<TechnicalSkillAssessment> detailRows =
            FXCollections.observableArrayList();
    private final TableView<TechnicalSkillAssessment> detailTable = new TableView<>();

    private final Map<Integer, String> employeeLabels = new HashMap<>();
    private final Label modusPreviewLabel = new Label("Modus: -");

    public TechnicalSkillController() {
        setSpacing(14);
        setPadding(new Insets(20));
        getStyleClass().add("view-panel");

        Label title = new Label("Penilaian Kemampuan Teknis (C2)");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label("Input 4 aspek kemampuan teknis per pegawai. Nilai C2 dihitung otomatis dari predikat terbanyak");
        subtitle.getStyleClass().add("section-subtitle");

        configureCombos();

        GridPane formGrid = new GridPane();
        formGrid.setHgap(12);
        formGrid.setVgap(10);
        formGrid.setPadding(new Insets(12));
        formGrid.getStyleClass().add("card-box");

        formGrid.add(new Label("Periode:"), 0, 0);
        formGrid.add(periodCombo, 1, 0);
        formGrid.add(new Label("Pegawai:"), 2, 0);
        formGrid.add(employeeCombo, 3, 0);

        int col = 0;
        int row = 1;
        for (String aspectCode : DataProcessingService.TECHNICAL_ASPECT_CODES) {
            ComboBox<String> cb = new ComboBox<>(
                    FXCollections.observableArrayList(DataProcessingService.TECHNICAL_PREDICATE_ORDER)
            );
            cb.setPrefWidth(190);
            cb.setValue("Cukup");
            cb.setOnAction(e -> updateModusPreview());
            aspectCombos.put(aspectCode, cb);

            String labelText = DataProcessingService.TECHNICAL_ASPECT_LABELS.get(aspectCode) + ":";
            formGrid.add(new Label(labelText), col * 2, row);
            formGrid.add(cb, col * 2 + 1, row);

            col++;
            if (col == 2) {
                col = 0;
                row++;
            }
        }

        modusPreviewLabel.getStyleClass().add("total-label");

        Button saveButton = new Button("Simpan 4 Aspek & Sinkron C2");
        saveButton.getStyleClass().add("btn-primary");
        saveButton.setOnAction(e -> saveEmployeeAspects());

        Button syncRefreshButton = new Button("Sinkronkan & Refresh");
        syncRefreshButton.getStyleClass().add("btn-teal");
        syncRefreshButton.setOnAction(e -> syncAllToC2());

        HBox actions = new HBox(10, saveButton, syncRefreshButton, modusPreviewLabel);
        actions.setAlignment(Pos.CENTER_LEFT);

        buildSummaryTable();
        buildDetailTable();

        TabPane tabs = new TabPane();
        Tab summaryTab = new Tab("Rekap Modus (C2)", summaryTable);
        summaryTab.setClosable(false);
        Tab detailTab = new Tab("Detail 4 Aspek", detailTable);
        detailTab.setClosable(false);
        tabs.getTabs().addAll(summaryTab, detailTab);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        getChildren().addAll(new VBox(4, title, subtitle), formGrid, actions, tabs);

        loadMasterData();
        loadData();
        updateModusPreview();

        periodCombo.setOnAction(e -> {
            loadData();
            loadSelectedEmployeeAspects();
        });
        employeeCombo.setOnAction(e -> loadSelectedEmployeeAspects());
        summaryTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                employeeCombo.getItems().stream()
                        .filter(emp -> emp.getId() == n.employeeId())
                        .findFirst()
                        .ifPresent(employeeCombo::setValue);
            }
        });
    }

    private void configureCombos() {
        periodCombo.setPrefWidth(200);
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

        employeeCombo.setPrefWidth(260);
        employeeCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Employee e) {
                return e == null ? "" : e.getCode() + " - " + e.getInitials();
            }

            @Override
            public Employee fromString(String s) {
                return null;
            }
        });
    }

    private void buildSummaryTable() {
        TableColumn<DataProcessingService.TechnicalSummaryRow, String> codeCol = new TableColumn<>("Kode");
        codeCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().code()));
        codeCol.setMaxWidth(80);

        TableColumn<DataProcessingService.TechnicalSummaryRow, String> nameCol = new TableColumn<>("Nama Pegawai");
        nameCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().name()));

        TableColumn<DataProcessingService.TechnicalSummaryRow, String> skCol = new TableColumn<>("SK");
        skCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().countSangatKurang())));
        skCol.setMaxWidth(60);

        TableColumn<DataProcessingService.TechnicalSummaryRow, String> kCol = new TableColumn<>("K");
        kCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().countKurang())));
        kCol.setMaxWidth(60);

        TableColumn<DataProcessingService.TechnicalSummaryRow, String> cCol = new TableColumn<>("C");
        cCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().countCukup())));
        cCol.setMaxWidth(60);

        TableColumn<DataProcessingService.TechnicalSummaryRow, String> bCol = new TableColumn<>("B");
        bCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().countBaik())));
        bCol.setMaxWidth(60);

        TableColumn<DataProcessingService.TechnicalSummaryRow, String> sbCol = new TableColumn<>("SB");
        sbCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.valueOf(c.getValue().countSangatBaik())));
        sbCol.setMaxWidth(60);

        TableColumn<DataProcessingService.TechnicalSummaryRow, String> modusCol = new TableColumn<>("Predikat Terbanyak (Modus)");
        modusCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().modusPredicate()));

        TableColumn<DataProcessingService.TechnicalSummaryRow, String> valCol = new TableColumn<>("Nilai C2");
        valCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                c.getValue().nilaiC2() == 0 ? "-" : String.format(Locale.US, "%.0f", c.getValue().nilaiC2())
        ));
        valCol.setMaxWidth(90);

        summaryTable.getColumns().addAll(codeCol, nameCol, skCol, kCol, cCol, bCol, sbCol, modusCol, valCol);
        summaryTable.setItems(summaryRows);
        summaryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        summaryTable.setPlaceholder(new Label("Belum ada data kemampuan teknis pada periode ini."));
    }

    private void buildDetailTable() {
        TableColumn<TechnicalSkillAssessment, String> empCol = new TableColumn<>("Pegawai");
        empCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                employeeLabels.getOrDefault(c.getValue().getEmployeeId(), "-")
        ));

        TableColumn<TechnicalSkillAssessment, String> aspectCol = new TableColumn<>("Aspek Teknis");
        aspectCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                DataProcessingService.TECHNICAL_ASPECT_LABELS.getOrDefault(
                        c.getValue().getAspectCode(), c.getValue().getAspectCode()
                )
        ));

        TableColumn<TechnicalSkillAssessment, String> predCol = new TableColumn<>("Predikat");
        predCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getPredicate()));

        TableColumn<TechnicalSkillAssessment, String> valCol = new TableColumn<>("Nilai");
        valCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.format(Locale.US, "%.0f", c.getValue().getNumericValue())
        ));

        detailTable.getColumns().addAll(empCol, aspectCol, predCol, valCol);
        detailTable.setItems(detailRows);
        detailTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        detailTable.setPlaceholder(new Label("Belum ada detail aspek kemampuan teknis."));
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
            employeeCombo.setItems(FXCollections.observableArrayList(employees));
            if (!employees.isEmpty()) {
                employeeCombo.getSelectionModel().selectFirst();
            }
            loadSelectedEmployeeAspects();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal memuat data master: " + e.getMessage());
        }
    }

    private void loadData() {
        AssessmentPeriod period = periodCombo.getValue();
        if (period == null) {
            summaryRows.clear();
            detailRows.clear();
            return;
        }
        try {
            DataProcessingService.ProcessingSnapshot snap = processingService.buildSnapshot(period.getId());
            summaryRows.setAll(snap.c2Rows());
            detailRows.setAll(technicalRepository.findByPeriod(period.getId()));
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal memuat kemampuan teknis: " + e.getMessage());
        }
    }

    private void loadSelectedEmployeeAspects() {
        AssessmentPeriod period = periodCombo.getValue();
        Employee employee = employeeCombo.getValue();
        if (period == null || employee == null) {
            return;
        }
        try {
            List<TechnicalSkillAssessment> existing =
                    technicalRepository.findByEmployeeAndPeriod(employee.getId(), period.getId());
            Map<String, String> byAspect = new HashMap<>();
            for (TechnicalSkillAssessment item : existing) {
                byAspect.put(item.getAspectCode(), item.getPredicate());
            }
            for (Map.Entry<String, ComboBox<String>> entry : aspectCombos.entrySet()) {
                entry.getValue().setValue(byAspect.getOrDefault(entry.getKey(), "Cukup"));
            }
            updateModusPreview();
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal memuat aspek pegawai: " + e.getMessage());
        }
    }

    private void updateModusPreview() {
        List<TechnicalSkillAssessment> temp = new ArrayList<>();
        for (Map.Entry<String, ComboBox<String>> entry : aspectCombos.entrySet()) {
            String pred = entry.getValue().getValue();
            if (pred != null) {
                temp.add(new TechnicalSkillAssessment(0, 0, 0, entry.getKey(), pred, 0));
            }
        }
        String modus = processingService.calculateTechnicalModus(temp);
        int val = DataProcessingService.TECHNICAL_PREDICATE_ORDER.indexOf(modus) + 1;
        modusPreviewLabel.setText("Pratinjau Modus: " + modus + " (Nilai " + val + ")");
    }

    private void saveEmployeeAspects() {
        AssessmentPeriod period = periodCombo.getValue();
        Employee employee = employeeCombo.getValue();
        if (period == null || employee == null) {
            showAlert(Alert.AlertType.WARNING, "Pilih periode dan pegawai terlebih dahulu.");
            return;
        }
        try {
            Criteria c2 = criteriaRepository.findByCode("C2");
            Map<String, Double> subMap = processingService.loadSubcriteriaValueMap(c2.getId());

            for (Map.Entry<String, ComboBox<String>> entry : aspectCombos.entrySet()) {
                String predicate = entry.getValue().getValue();
                if (predicate == null || predicate.isBlank()) {
                    showAlert(Alert.AlertType.WARNING, "Lengkapi seluruh 4 aspek kemampuan teknis.");
                    return;
                }
                double numeric = processingService.lookupRatingValue(subMap, predicate);
                technicalRepository.save(new TechnicalSkillAssessment(
                        0, employee.getId(), period.getId(), entry.getKey(), predicate, numeric
                ));
            }

            processingService.syncTechnicalSkillToC2(period.getId());
            loadData();
            showAlert(Alert.AlertType.INFORMATION,
                    "4 aspek kemampuan teknis " + employee.getCode() + " berhasil disimpan dan disinkronkan ke C2.");
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal menyimpan penilaian teknis: " + e.getMessage());
        }
    }

    private void syncAllToC2() {
        AssessmentPeriod period = periodCombo.getValue();
        if (period == null) {
            showAlert(Alert.AlertType.WARNING, "Pilih periode terlebih dahulu.");
            return;
        }
        try {
            int count = processingService.syncTechnicalSkillToC2(period.getId());
            loadData();
            showAlert(Alert.AlertType.INFORMATION,
                    "Berhasil menyinkronkan kriteria C2 untuk " + count + " pegawai dan memperbarui tabel.");
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal sinkronisasi C2: " + e.getMessage());
        }
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
