package org.spkaras.controller;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import org.spkaras.model.AssessmentPeriod;
import org.spkaras.repository.AssessmentPeriodRepository;
import org.spkaras.service.DataProcessingService;

import java.sql.SQLException;
import java.util.Locale;

public class DataProcessingController extends VBox {

    private final AssessmentPeriodRepository periodRepository = new AssessmentPeriodRepository();
    private final DataProcessingService processingService = new DataProcessingService();

    private final ComboBox<AssessmentPeriod> periodCombo = new ComboBox<>();
    private final Label infoLabel = new Label();

    private final TableView<DataProcessingService.RocWeightRow> rocTable = new TableView<>();
    private final TableView<DataProcessingService.AttendanceSummaryRow> c1Table = new TableView<>();
    private final TableView<DataProcessingService.TechnicalSummaryRow> c2Table = new TableView<>();
    private final TableView<DataProcessingService.AssessmentSummaryRow> c3Table = new TableView<>();
    private final TableView<DataProcessingService.AssessmentSummaryRow> c4Table = new TableView<>();
    private final TableView<DataProcessingService.TeamworkSummaryRow> c5Table = new TableView<>();
    private final TableView<DataProcessingService.DecisionMatrixRow> matrixTable = new TableView<>();

    public DataProcessingController() {
        setSpacing(14);
        setPadding(new Insets(20));
        getStyleClass().add("view-panel");

        Label title = new Label("Pengolahan Data");
        title.getStyleClass().add("section-title");
        Label subtitle = new Label("Lihat ringkasan bobot penilaian dan nilai akhir pegawai (C1–C5) yang sudah diubah menjadi angka sebelum dihitung peringkatnya.");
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
        periodCombo.setOnAction(e -> loadSnapshot());

        Button syncRefreshBtn = new Button("Sinkronkan & Refresh");
        syncRefreshBtn.getStyleClass().add("btn-teal");
        syncRefreshBtn.setOnAction(e -> syncAll());

        HBox controls = new HBox(10,
                new Label("Periode:"), periodCombo, syncRefreshBtn
        );
        controls.setAlignment(Pos.CENTER_LEFT);

        infoLabel.getStyleClass().add("total-label");

        buildTables();

        TabPane tabs = new TabPane();
        tabs.getTabs().addAll(
                makeTab("A. Bobot ROC", rocTable),
                makeTab("C1 Absensi", c1Table),
                makeTab("C2 Kemampuan Teknis", c2Table),
                makeTab("C3 Kedisiplinan", c3Table),
                makeTab("C4 Kualitas Pelayanan", c4Table),
                makeTab("C5 Kerja Sama Tim", c5Table),
                makeTab("D. Hasil Konversi", matrixTable)
        );
        VBox.setVgrow(tabs, Priority.ALWAYS);

        getChildren().addAll(new VBox(4, title, subtitle), controls, infoLabel, tabs);

        loadPeriods();
        loadSnapshot();
    }

    private Tab makeTab(String title, TableView<?> table) {
        VBox wrapper = new VBox(table);
        wrapper.setPadding(new Insets(10));
        VBox.setVgrow(table, Priority.ALWAYS);
        Tab tab = new Tab(title, wrapper);
        tab.setClosable(false);
        return tab;
    }

    private void buildTables() {
        // ROC Table
        rocTable.getColumns().addAll(
                col("Kode", (DataProcessingService.RocWeightRow r) -> r.code(), 80),
                col("Kriteria", DataProcessingService.RocWeightRow::name, 220),
                col("Jenis", DataProcessingService.RocWeightRow::type, 100),
                col("Nilai ROC (Eksak)", r -> String.format(Locale.US, "%.4f", r.rawRoc()), 140),
                col("Bobot", r -> String.format(Locale.US, "%.3f", r.weight()), 120)
        );
        rocTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // C1 Absensi
        c1Table.getColumns().addAll(
                col("Kode", (DataProcessingService.AttendanceSummaryRow r) -> r.code(), 65),
                col("Nama Pegawai", DataProcessingService.AttendanceSummaryRow::name, 220),
                col("H", r -> String.valueOf(r.hadir()), 50),
                col("T", r -> String.valueOf(r.terlambat()), 50),
                col("I", r -> String.valueOf(r.izin()), 50),
                col("S", r -> String.valueOf(r.sakit()), 50),
                col("TH", r -> String.valueOf(r.tidakHadir()), 55),
                col("Hadir (H+T)", r -> String.valueOf(r.totalHadir()), 90),
                col("Hari Kerja", r -> String.valueOf(r.workingDays()), 85),
                col("Nilai C1", r -> String.format(Locale.US, "%.2f", r.nilaiC1()), 85)
        );
        c1Table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // C2 Kemampuan Teknis
        c2Table.getColumns().addAll(
                col("Kode", (DataProcessingService.TechnicalSummaryRow r) -> r.code(), 65),
                col("Nama Pegawai", DataProcessingService.TechnicalSummaryRow::name, 220),
                col("Predikat (Modus)", DataProcessingService.TechnicalSummaryRow::modusPredicate, 130),
                col("Nilai C2", r -> String.format(Locale.US, "%.0f", r.nilaiC2()), 80),
                col("SK", r -> String.valueOf(r.countSangatKurang()), 50),
                col("K", r -> String.valueOf(r.countKurang()), 50),
                col("C", r -> String.valueOf(r.countCukup()), 50),
                col("B", r -> String.valueOf(r.countBaik()), 50),
                col("SB", r -> String.valueOf(r.countSangatBaik()), 50)
        );
        c2Table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // C3 Kedisiplinan
        c3Table.getColumns().addAll(
                col("Kode", (DataProcessingService.AssessmentSummaryRow r) -> r.code(), 70),
                col("Nama Pegawai", DataProcessingService.AssessmentSummaryRow::name, 240),
                col("Pola Datang dan Pulang", DataProcessingService.AssessmentSummaryRow::predicate, 280),
                col("Nilai C3", r -> String.format(Locale.US, "%.0f", r.numericValue()), 90)
        );
        c3Table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // C4 Kualitas Pelayanan
        c4Table.getColumns().addAll(
                col("Kode", (DataProcessingService.AssessmentSummaryRow r) -> r.code(), 70),
                col("Nama Pegawai", DataProcessingService.AssessmentSummaryRow::name, 240),
                col("Kualitas Pelayanan", DataProcessingService.AssessmentSummaryRow::predicate, 180),
                col("Nilai C4", r -> String.format(Locale.US, "%.0f", r.numericValue()), 90)
        );
        c4Table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        // C5 Kerja Sama Tim
        c5Table.getColumns().addAll(
                col("Kode", (DataProcessingService.TeamworkSummaryRow r) -> r.code(), 70),
                col("Nama Pegawai", DataProcessingService.TeamworkSummaryRow::name, 240),
                col("Jumlah Hadir", r -> r.totalPresent() + " (dari " + r.totalEvents() + " kegiatan)", 160),
                col("Sub-Kriteria", DataProcessingService.TeamworkSummaryRow::label, 140),
                col("Nilai C5", r -> String.format(Locale.US, "%.0f", r.nilaiC5()), 90)
        );
        c5Table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        //Hasol Konversi Data Alternatif
        matrixTable.getColumns().addAll(
                col("Kode", (DataProcessingService.DecisionMatrixRow r) -> r.code(), 70),
                col("Nama Pegawai", DataProcessingService.DecisionMatrixRow::name, 240),
                col("C1", r -> String.format(Locale.US, "%.2f", r.c1()), 90),
                col("C2", r -> String.format(Locale.US, "%.0f", r.c2()), 80),
                col("C3", r -> String.format(Locale.US, "%.0f", r.c3()), 80),
                col("C4", r -> String.format(Locale.US, "%.0f", r.c4()), 80),
                col("C5", r -> String.format(Locale.US, "%.0f", r.c5()), 80)
        );
        matrixTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private <T> TableColumn<T, String> col(String header, java.util.function.Function<T, String> getter, double prefWidth) {
        TableColumn<T, String> column = new TableColumn<>(header);
        column.setCellValueFactory(c -> new ReadOnlyStringWrapper(getter.apply(c.getValue())));
        column.setPrefWidth(prefWidth);
        return column;
    }

    private void loadPeriods() {
        try {
            var periods = periodRepository.findAll();
            periodCombo.setItems(FXCollections.observableArrayList(periods));
            if (!periods.isEmpty()) {
                periodCombo.getSelectionModel().selectFirst();
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal memuat periode: " + e.getMessage());
        }
    }

    private void loadSnapshot() {
        AssessmentPeriod period = periodCombo.getValue();
        if (period == null) {
            infoLabel.setText("Belum ada periode penilaian.");
            return;
        }
        try {
            DataProcessingService.ProcessingSnapshot snap = processingService.buildSnapshot(period.getId());
            rocTable.setItems(FXCollections.observableArrayList(snap.rocWeights()));
            c1Table.setItems(FXCollections.observableArrayList(snap.c1Rows()));
            c2Table.setItems(FXCollections.observableArrayList(snap.c2Rows()));
            c3Table.setItems(FXCollections.observableArrayList(snap.c3Rows()));
            c4Table.setItems(FXCollections.observableArrayList(snap.c4Rows()));
            c5Table.setItems(FXCollections.observableArrayList(snap.c5Rows()));
            matrixTable.setItems(FXCollections.observableArrayList(snap.matrixRows()));

            double totalWeight = snap.rocWeights().stream().mapToDouble(DataProcessingService.RocWeightRow::weight).sum();
            infoLabel.setText(String.format(
                    Locale.US,
                    "Periode: %s | Hari Kerja Efektif: %d | Jumlah Pegawai: %d | Total Bobot: %.3f",
                    period.getPeriodName(), period.getWorkingDays(), snap.matrixRows().size(), totalWeight
            ));
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal memuat pengolahan data: " + e.getMessage());
        }
    }

    private void syncAll() {
        AssessmentPeriod period = periodCombo.getValue();
        if (period == null) {
            showAlert(Alert.AlertType.WARNING, "Pilih periode terlebih dahulu.");
            return;
        }
        try {
            int total = processingService.syncAllDerivedData(period.getId());
            loadSnapshot();
            showAlert(Alert.AlertType.INFORMATION,
                    "Sinkronisasi selesai (" + total + " entri C1/C2/C5 diperbarui dari tabel detail).");
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Gagal sinkronisasi: " + e.getMessage());
        }
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
