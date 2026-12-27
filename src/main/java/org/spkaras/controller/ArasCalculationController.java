package org.spkaras.controller;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import org.spkaras.model.ArasResult;
import org.spkaras.model.AssessmentPeriod;
import org.spkaras.model.CalculationDetail;
import org.spkaras.model.CalculationRun;
import org.spkaras.model.Criteria;
import org.spkaras.repository.AssessmentPeriodRepository;
import org.spkaras.repository.CalculationRepository;
import org.spkaras.repository.CriteriaRepository;
import org.spkaras.service.ArasCalculationService;
import org.spkaras.service.ArasPdfExporter;

import java.sql.SQLException;
import java.util.*;

public class ArasCalculationController extends VBox {

    private final AssessmentPeriodRepository periodRepository = new AssessmentPeriodRepository();
    private final CalculationRepository calculationRepository = new CalculationRepository();
    private final CriteriaRepository criteriaRepository = new CriteriaRepository();
    private final ArasCalculationService calculationService = new ArasCalculationService();

    private final ComboBox<AssessmentPeriod> periodCombo = new ComboBox<>();
    private final ObservableList<ArasResult> rankingList = FXCollections.observableArrayList();
    private final TableView<ArasResult> rankingTable = new TableView<>();

    private final TableView<ArasCalculationService.MatrixRow> stage1Table = new TableView<>();
    private final TableView<ArasCalculationService.MatrixRow> stage2Table = new TableView<>();
    private final TableView<ArasCalculationService.MatrixRow> stage3Table = new TableView<>();
    private final TableView<ArasResult> stage4Table = new TableView<>();
    private final TableView<CalculationRun> historyTable = new TableView<>();

    private final Label summaryBanner = new Label("Pilih periode dan klik 'Hitung & Simpan ARAS' untuk melihat hasil.");
    private final Label conclusionLabel = new Label("-");
    private final Label s0Label = new Label("S0 = -");

    // laporan untuk cetak PDF
    private int currentRunId = -1;
    private List<Criteria> currentCriteria = List.of();
    private double[] currentWeights = new double[0];
    private double[] currentColumnSums = new double[0];
    private double currentS0 = 0.0;
    private String currentPdfInfo = "";

    public ArasCalculationController() {
        setSpacing(14);
        setPadding(new Insets(20));
        getStyleClass().add("view-panel");

        Label title = new Label("Perhitungan Metode ARAS");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label("Tahap 1–5: Matriks X & A0, Normalisasi R, Terbobot D, Si/S0/Ki, Ranking, Klasifikasi & Riwayat.");
        subtitle.getStyleClass().add("section-subtitle");

        periodCombo.setPrefWidth(220);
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
        periodCombo.setOnAction(e -> loadHistory());

        Button calculateButton = new Button("Hitung & Simpan ARAS");
        calculateButton.getStyleClass().add("btn-primary");
        calculateButton.setOnAction(e -> calculateAras());

        Button printButton = new Button("Cetak PDF");
        printButton.getStyleClass().add("btn-teal");
        printButton.setOnAction(e -> printPdf());

        Button refreshButton = new Button("Refresh");
        refreshButton.setOnAction(e -> refreshView());

        HBox controls = new HBox(10,
                new Label("Periode:"), periodCombo, calculateButton, printButton, refreshButton
        );
        controls.setAlignment(Pos.CENTER_LEFT);

        summaryBanner.getStyleClass().add("total-label");
        s0Label.getStyleClass().add("total-label");
        conclusionLabel.setWrapText(true);
        conclusionLabel.setMinHeight(Region.USE_PREF_SIZE);
        conclusionLabel.setMaxWidth(Double.MAX_VALUE);
        conclusionLabel.getStyleClass().add("conclusion-box");

        buildRankingTable();
        buildMatrixTable(stage1Table, 3, true);
        buildMatrixTable(stage2Table, 3, false);
        buildMatrixTable(stage3Table, 3, false);
        buildStage4Table();
        buildHistoryTable();

        TabPane tabs = new TabPane();
        tabs.getTabs().addAll(
                wrapTab("Tahap 5: Ranking & Klasifikasi", buildRankingPane()),
                wrapTab("Tahap 1: Matriks X & A0", stage1Table),
                wrapTab("Tahap 2: Normalisasi (R)", stage2Table),
                wrapTab("Tahap 3: Terbobot (D)", stage3Table),
                wrapTab("Tahap 4: Si, S0 & Ki", buildStage4Pane()),
                wrapTab("Riwayat Hasil Sebelumnya", buildHistoryPane())
        );
        VBox.setVgrow(tabs, Priority.ALWAYS);

        getChildren().addAll(
                new VBox(4, title, subtitle),
                controls,
                summaryBanner,
                tabs
        );

        loadPeriods();
        loadHistory();
        loadLatestSavedRunIfAvailable();
    }

    private Tab wrapTab(String title, javafx.scene.Node node) {
        VBox box = new VBox(node);
        box.setPadding(new Insets(10));
        VBox.setVgrow(node, Priority.ALWAYS);
        Tab tab = new Tab(title, box);
        tab.setClosable(false);
        return tab;
    }

    private VBox buildRankingPane() {
        VBox box = new VBox(10, rankingTable, conclusionLabel);
        VBox.setVgrow(rankingTable, Priority.ALWAYS);
        return box;
    }

    private VBox buildStage4Pane() {
        VBox box = new VBox(10, s0Label, stage4Table);
        VBox.setVgrow(stage4Table, Priority.ALWAYS);
        return box;
    }

    private VBox buildHistoryPane() {
        Button loadRunBtn = new Button("Tampilkan Hasil Ini");
        loadRunBtn.getStyleClass().add("btn-primary");
        loadRunBtn.setOnAction(e -> loadSelectedHistoryRun());

        Button deleteRunBtn = new Button("Hapus Riwayat");
        deleteRunBtn.getStyleClass().add("btn-danger");
        deleteRunBtn.setOnAction(e -> deleteSelectedHistoryRun());

        HBox buttons = new HBox(10, loadRunBtn, deleteRunBtn);
        VBox box = new VBox(10, buttons, historyTable);
        VBox.setVgrow(historyTable, Priority.ALWAYS);
        return box;
    }

    private void buildRankingTable() {
        TableColumn<ArasResult, Integer> rankCol = new TableColumn<>("Peringkat");
        rankCol.setCellValueFactory(new PropertyValueFactory<>("ranking"));
        rankCol.setMaxWidth(90);

        TableColumn<ArasResult, String> codeCol = new TableColumn<>("Kode");
        codeCol.setCellValueFactory(new PropertyValueFactory<>("employeeCode"));
        codeCol.setMaxWidth(80);

        TableColumn<ArasResult, String> nameCol = new TableColumn<>("Nama Pegawai");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("employeeName"));

        TableColumn<ArasResult, String> siCol = new TableColumn<>("Nilai Si");
        siCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.format(Locale.US, "%.4f", c.getValue().getSi())
        ));
        siCol.setMaxWidth(110);

        TableColumn<ArasResult, String> kiCol = new TableColumn<>("Nilai Ki");
        kiCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.format(Locale.US, "%.4f", ArasCalculationService.round4(c.getValue().getKi()))
        ));
        kiCol.setMaxWidth(110);

        TableColumn<ArasResult, String> ketCol = new TableColumn<>("Keterangan");
        ketCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                ArasCalculationService.classify(c.getValue().getKi())
        ));
        ketCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    String color = switch (item) {
                        case "Sangat Baik" -> "#0f766e";
                        case "Baik" -> "#1d4ed8";
                        case "Cukup Baik" -> "#b45309";
                        case "Tidak Baik" -> "#c2410c";
                        default -> "#dc2626";
                    };
                    setStyle("-fx-font-weight: bold; -fx-text-fill: " + color + ";");
                }
            }
        });
        ketCol.setPrefWidth(160);

        rankingTable.getColumns().addAll(rankCol, codeCol, nameCol, siCol, kiCol, ketCol);
        rankingTable.setItems(rankingList);
        rankingTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        rankingTable.setPlaceholder(new Label("Belum ada hasil perhitungan ARAS."));
    }

    private void buildMatrixTable(TableView<ArasCalculationService.MatrixRow> table, int decimals, boolean isDecisionMatrix) {
        TableColumn<ArasCalculationService.MatrixRow, String> altCol = new TableColumn<>("Alternatif");
        altCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().alternativeCode()));
        altCol.setMaxWidth(90);

        TableColumn<ArasCalculationService.MatrixRow, String> nameCol = new TableColumn<>("Keterangan / Pegawai");
        nameCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().employeeName()));

        table.getColumns().addAll(altCol, nameCol);
        String fmt = "%." + decimals + "f";
        for (int j = 0; j < 5; j++) {
            final int colIdx = j;
            String code = ArasCalculationService.CRITERIA_CODES.get(j);
            TableColumn<ArasCalculationService.MatrixRow, String> cCol = new TableColumn<>(code);
            cCol.setCellValueFactory(c -> {
                double val = c.getValue().values()[colIdx];
                if (isDecisionMatrix && colIdx > 0 && Math.abs(val - Math.rint(val)) < 1e-9) {
                    return new ReadOnlyStringWrapper(String.format(Locale.US, "%.0f", val));
                }
                return new ReadOnlyStringWrapper(String.format(Locale.US, fmt, val));
            });
            cCol.setPrefWidth(95);
            table.getColumns().add(cCol);
        }

        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Lakukan perhitungan ARAS terlebih dahulu."));
    }

    private void buildStage4Table() {
        TableColumn<ArasResult, String> codeCol = new TableColumn<>("Alternatif");
        codeCol.setCellValueFactory(new PropertyValueFactory<>("employeeCode"));
        codeCol.setMaxWidth(90);

        TableColumn<ArasResult, String> nameCol = new TableColumn<>("Nama Pegawai");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("employeeName"));

        TableColumn<ArasResult, String> siCol = new TableColumn<>("Si");
        siCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.format(Locale.US, "%.6f", c.getValue().getSi())));

        TableColumn<ArasResult, String> kiCol = new TableColumn<>("Ki (Si ÷ S0)");
        kiCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(String.format(Locale.US, "%.6f", c.getValue().getKi())));

        TableColumn<ArasResult, String> kiRoundCol = new TableColumn<>("Ki (4 desimal)");
        kiRoundCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.format(Locale.US, "%.4f", ArasCalculationService.round4(c.getValue().getKi()))
        ));

        TableColumn<ArasResult, Integer> rankCol = new TableColumn<>("Ranking");
        rankCol.setCellValueFactory(new PropertyValueFactory<>("ranking"));
        rankCol.setMaxWidth(85);

        stage4Table.getColumns().addAll(codeCol, nameCol, siCol, kiCol, kiRoundCol, rankCol);
        stage4Table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        stage4Table.setPlaceholder(new Label("Belum ada data perhitungan."));
    }

    private void buildHistoryTable() {
        TableColumn<CalculationRun, Integer> idCol = new TableColumn<>("Run ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        idCol.setMaxWidth(80);

        TableColumn<CalculationRun, String> periodCol = new TableColumn<>("Periode");
        periodCol.setCellValueFactory(new PropertyValueFactory<>("periodName"));

        TableColumn<CalculationRun, String> weightCol = new TableColumn<>("Total Bobot");
        weightCol.setCellValueFactory(c -> new ReadOnlyStringWrapper(
                String.format(Locale.US, "%.3f", c.getValue().getTotalWeight())
        ));
        weightCol.setMaxWidth(120);

        TableColumn<CalculationRun, String> timeCol = new TableColumn<>("Waktu Perhitungan");
        timeCol.setCellValueFactory(new PropertyValueFactory<>("calculatedAt"));

        historyTable.getColumns().addAll(idCol, periodCol, weightCol, timeCol);
        historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        historyTable.setPlaceholder(new Label("Belum ada Riwayat hasil perhitungan sebelumnya."));
    }

    private void loadPeriods() {
        try {
            periodCombo.setItems(FXCollections.observableArrayList(periodRepository.findAll()));
            if (!periodCombo.getItems().isEmpty()) {
                periodCombo.getSelectionModel().selectFirst();
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal memuat periode: " + e.getMessage());
        }
    }

    private void loadHistory() {
        AssessmentPeriod period = periodCombo.getValue();
        try {
            if (period == null) {
                historyTable.getItems().clear();
            } else {
                historyTable.setItems(FXCollections.observableArrayList(
                        calculationRepository.findRunsByPeriod(period.getId())
                ));
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal memuat riwayat perhitungan: " + e.getMessage());
        }
    }

    private void refreshView() {
        loadHistory();
        if (historyTable.getItems().isEmpty()) {
            clearCalculationView();
            return;
        }
        boolean currentStillExists = historyTable.getItems().stream()
                .anyMatch(r -> r.getId() == currentRunId);
        if (!currentStillExists) {
            loadLatestSavedRunIfAvailable();
        }
    }

    private void clearCalculationView() {
        stage1Table.getItems().clear();
        stage2Table.getItems().clear();
        stage3Table.getItems().clear();
        stage4Table.getItems().clear();
        rankingList.clear();

        currentRunId = -1;
        currentCriteria = List.of();
        currentWeights = new double[0];
        currentColumnSums = new double[0];
        currentS0 = 0.0;
        currentPdfInfo = "";

        s0Label.setText("S0 = -");
        summaryBanner.setText("Pilih periode dan klik 'Hitung & Simpan ARAS' untuk melihat hasil.");
        conclusionLabel.setText("-");
    }

    private void loadLatestSavedRunIfAvailable() {
        if (!historyTable.getItems().isEmpty()) {
            historyTable.getSelectionModel().selectFirst();
            loadRunToView(historyTable.getItems().get(0));
        } else {
            clearCalculationView();
        }
    }

    private void calculateAras() {
        AssessmentPeriod period = periodCombo.getValue();
        if (period == null) {
            showAlert(Alert.AlertType.WARNING, "Pilih periode penilaian terlebih dahulu.");
            return;
        }

        try {
            ArasCalculationService.ArasCalculationOutput output =
                    calculationService.calculateAndSave(period.getId());

            stage1Table.setItems(FXCollections.observableArrayList(output.decisionMatrix()));
            stage2Table.setItems(FXCollections.observableArrayList(output.normalizedMatrix()));
            stage3Table.setItems(FXCollections.observableArrayList(output.weightedMatrix()));
            stage4Table.setItems(FXCollections.observableArrayList(output.orderedResults()));
            rankingList.setAll(output.rankedResults());

            currentRunId = output.runId();
            currentCriteria = output.criteria();
            currentWeights = output.weights();
            currentColumnSums = output.columnSums();
            currentS0 = output.s0();
            currentPdfInfo = String.format(
                    Locale.US,
                    "Riwayat #%d | Total Bobot: %.3f | S0: %.4f",
                    output.runId(), output.totalWeight(), output.s0()
            );

            s0Label.setText(String.format(Locale.US, "Nilai Optimum S0 = %.6f (dibulatkan 4 desimal: %.4f)", output.s0(), output.s0()));
            summaryBanner.setText(String.format(
                    Locale.US,
                    "Run #%d tersimpan | Periode: %s | Total Bobot: %.3f | S0: %.4f | %d Alternatif",
                    output.runId(), period.getPeriodName(), output.totalWeight(), output.s0(), output.rankedResults().size()
            ));
            updateConclusion(output.rankedResults());
            loadHistory();

            showAlert(Alert.AlertType.INFORMATION,
                    "Perhitungan ARAS berhasil dilakukan dan disimpan ke database (Run #" + output.runId() + ").");
        } catch (SQLException | IllegalStateException e) {
            showAlert(Alert.AlertType.ERROR, "Perhitungan gagal: " + e.getMessage());
        }
    }

    private void loadSelectedHistoryRun() {
        CalculationRun run = historyTable.getSelectionModel().getSelectedItem();
        if (run == null) {
            showAlert(Alert.AlertType.WARNING, "Pilih riwayat perhitungan yang ingin dimuat.");
            return;
        }
        loadRunToView(run);
    }

    private void loadRunToView(CalculationRun run) {
        try {
            List<ArasResult> results = calculationRepository.findResultsByRun(run.getId());
            List<CalculationDetail> details = calculationRepository.findDetailsByRun(run.getId());

            rankingList.setAll(results);
            List<ArasResult> orderedByCode = new ArrayList<>(results);
            orderedByCode.sort(Comparator.comparing(ArasResult::getEmployeeCode));
            stage4Table.setItems(FXCollections.observableArrayList(orderedByCode));

            Map<String, String> nameMap = new HashMap<>();
            nameMap.put("A0", "Nilai Optimum (A0)");
            for (ArasResult r : results) {
                nameMap.put(r.getEmployeeCode(), r.getEmployeeName());
            }

            Map<String, double[]> rawMap = new LinkedHashMap<>();
            Map<String, double[]> transMap = new LinkedHashMap<>();
            Map<String, double[]> normMap = new LinkedHashMap<>();
            Map<String, double[]> weightMap = new LinkedHashMap<>();
            for (CalculationDetail d : details) {
                int idx = ArasCalculationService.CRITERIA_CODES.indexOf(d.getCriteriaCode());
                if (idx < 0) continue;
                rawMap.computeIfAbsent(d.getAlternativeCode(), k -> new double[5])[idx] = d.getRawValue();
                transMap.computeIfAbsent(d.getAlternativeCode(), k -> new double[5])[idx] = d.getTransformedValue();
                normMap.computeIfAbsent(d.getAlternativeCode(), k -> new double[5])[idx] = d.getNormalizedValue();
                weightMap.computeIfAbsent(d.getAlternativeCode(), k -> new double[5])[idx] = d.getWeightedValue();
            }

            stage1Table.setItems(FXCollections.observableArrayList(toMatrixRows(rawMap, nameMap)));
            stage2Table.setItems(FXCollections.observableArrayList(toMatrixRows(normMap, nameMap)));
            stage3Table.setItems(FXCollections.observableArrayList(toMatrixRows(weightMap, nameMap)));

            double s0 = 0;
            if (weightMap.containsKey("A0")) {
                for (double v : weightMap.get("A0")) s0 += v;
            }
            double[] colSums = new double[5];
            for (double[] vals : transMap.values()) {
                for (int j = 0; j < 5; j++) colSums[j] += vals[j];
            }

            // Susun PDF Riwayat
            List<Criteria> orderedCrit = new ArrayList<>();
            Map<String, Criteria> critByCode = new HashMap<>();
            for (Criteria c : criteriaRepository.findAll()) {
                critByCode.put(c.getCode(), c);
            }
            double[] inferredWeights = new double[5];
            double[] a0Norm = normMap.get("A0");
            double[] a0Weight = weightMap.get("A0");
            for (int j = 0; j < 5; j++) {
                String code = ArasCalculationService.CRITERIA_CODES.get(j);
                Criteria c = critByCode.get(code);
                if (c != null) orderedCrit.add(c);
                if (a0Norm != null && a0Weight != null && a0Norm[j] > 0) {
                    inferredWeights[j] = a0Weight[j] / a0Norm[j];
                } else if (c != null) {
                    inferredWeights[j] = c.getWeight();
                }
            }

            currentRunId = run.getId();
            currentCriteria = orderedCrit;
            currentWeights = inferredWeights;
            currentColumnSums = colSums;
            currentS0 = s0;
            currentPdfInfo = String.format(
                    Locale.US,
                    "Riwayit #%d | Total Bobot: %.3f | S0: %.4f | Waktu: %s",
                    run.getId(), run.getTotalWeight(), s0, run.getCalculatedAt()
            );
            s0Label.setText(String.format(Locale.US, "Nilai Optimum S0 = %.6f (dibulatkan 4 desimal: %.4f)", s0, s0));
            summaryBanner.setText(String.format(
                    Locale.US,
                    "Menampilkan Riwayat Hasil #%d (%s) | Total Bobot: %.3f | S0: %.4f | Waktu: %s",
                    run.getId(), run.getPeriodName(), run.getTotalWeight(), s0, run.getCalculatedAt()
            ));
            updateConclusion(results);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal memuat detail riwayat: " + e.getMessage());
        }
    }

    private List<ArasCalculationService.MatrixRow> toMatrixRows(
            Map<String, double[]> map,
            Map<String, String> nameMap
    ) {
        List<ArasCalculationService.MatrixRow> rows = new ArrayList<>();
        for (Map.Entry<String, double[]> entry : map.entrySet()) {
            rows.add(new ArasCalculationService.MatrixRow(
                    entry.getKey(),
                    nameMap.getOrDefault(entry.getKey(), "-"),
                    entry.getValue()
            ));
        }
        return rows;
    }

    private void deleteSelectedHistoryRun() {
        CalculationRun run = historyTable.getSelectionModel().getSelectedItem();
        if (run == null) {
            showAlert(Alert.AlertType.WARNING, "Pilih Riwayat yang ingin dihapus.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setHeaderText("Hapus Riwayat hasil #" + run.getId() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                calculationRepository.deleteRun(run.getId());
                refreshView();
                showAlert(Alert.AlertType.INFORMATION, "Riwayat hasil berhasil dihapus.");
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Gagal menghapus Riwayat: " + e.getMessage());
            }
        }
    }

    private void updateConclusion(List<ArasResult> results) {
        if (results.isEmpty()) {
            conclusionLabel.setText("-");
            return;
        }
        ArasResult first = results.get(0);
        ArasResult last = results.get(results.size() - 1);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(
                Locale.US,
                "Kesimpulan: Pegawai terbaik adalah %s (%s, Ki %.4f, %s).",
                first.getEmployeeCode(), first.getEmployeeName(),
                ArasCalculationService.round4(first.getKi()),
                ArasCalculationService.classify(first.getKi())
        ));
        if (results.size() >= 3) {
            ArasResult second = results.get(1);
            ArasResult third = results.get(2);
            sb.append(String.format(
                    Locale.US,
                    " Peringkat kedua %s (%s, Ki %.4f) dan peringkat ketiga %s (%s, Ki %.4f).",
                    second.getEmployeeCode(), second.getEmployeeName(), ArasCalculationService.round4(second.getKi()),
                    third.getEmployeeCode(), third.getEmployeeName(), ArasCalculationService.round4(third.getKi())
            ));
        }
        sb.append(String.format(
                Locale.US,
                " Peringkat terakhir %s (%s, Ki %.4f, %s) dapat menjadi prioritas pembinaan.",
                last.getEmployeeCode(), last.getEmployeeName(),
                ArasCalculationService.round4(last.getKi()),
                ArasCalculationService.classify(last.getKi())
        ));
        conclusionLabel.setText(sb.toString());
    }

    private void printPdf() {
        if (rankingList.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Lakukan perhitungan ARAS terlebih dahulu.");
            return;
        }
        AssessmentPeriod period = periodCombo.getValue();
        if (period == null) {
            showAlert(Alert.AlertType.WARNING, "Pilih periode penilaian.");
            return;
        }

        javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
        fileChooser.setTitle("Simpan Laporan PDF");
        fileChooser.setInitialFileName("Laporan_ARAS_" + period.getPeriodName().replace(" ", "_") + ".pdf");
        fileChooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PDF Files", "*.pdf"));

        java.io.File file = fileChooser.showSaveDialog(getScene().getWindow());
        if (file == null) return;

        try {
            new ArasPdfExporter().exportFull(
                    period.getPeriodName(),
                    currentPdfInfo,
                    currentCriteria,
                    currentWeights,
                    currentColumnSums,
                    currentS0,
                    stage1Table.getItems(),
                    stage2Table.getItems(),
                    stage3Table.getItems(),
                    stage4Table.getItems(),
                    rankingList,
                    file
            );
            showAlert(Alert.AlertType.INFORMATION, "PDF lengkap (Tahap 1–5) berhasil disimpan di:\n" + file.getAbsolutePath());
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Gagal membuat PDF: " + e.getMessage());
        }
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
