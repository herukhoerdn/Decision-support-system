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
import javafx.scene.control.cell.TextFieldTableCell;
import java.text.DecimalFormat;
import org.spkaras.model.ArasResult;
import org.spkaras.model.AssessmentPeriod;
import org.spkaras.repository.AssessmentPeriodRepository;
import org.spkaras.service.ArasCalculationService;
import org.spkaras.service.ArasPdfExporter;

import java.sql.SQLException;

public class ArasCalculationController extends VBox {

    private final AssessmentPeriodRepository periodRepository =
            new AssessmentPeriodRepository();

    private final ArasCalculationService calculationService =
            new ArasCalculationService();

    private final ComboBox<AssessmentPeriod> periodCombo =
            new ComboBox<>();

    private final ObservableList<ArasResult> resultList =
            FXCollections.observableArrayList();

    private final TableView<ArasResult> table =
            new TableView<>();

    public ArasCalculationController() {
        setSpacing(14);
        setPadding(new Insets(20));
        getStyleClass().add("view-panel");

        Label title = new Label("Hasil Perhitungan Metode ARAS");
        title.getStyleClass().add("section-title");

        periodCombo.setPrefWidth(200);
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

        Button calculateButton = new Button("Hitung ARAS");
        calculateButton.getStyleClass().add("btn-primary");
        calculateButton.setOnAction(e -> calculateAras());

        Button printButton = new Button("Cetak PDF");
        printButton.getStyleClass().add("btn-primary");
        printButton.setOnAction(e -> printPdf());

        HBox controls = new HBox(
                10,
                new Label("Periode:"),
                periodCombo,
                calculateButton,
                printButton
        );

        controls.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        createTable();
        VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);
        loadPeriods();

        getChildren().addAll(title, controls, table);
    }
    private void printPdf() {
        if (resultList.isEmpty()) {
            showAlert("Lakukan perhitungan ARAS terlebih dahulu.");
            return;
        }

        AssessmentPeriod period = periodCombo.getValue();

        if (period == null) {
            showAlert("Pilih periode penilaian.");
            return;
        }

        javafx.stage.FileChooser fileChooser =
                new javafx.stage.FileChooser();

        fileChooser.setTitle("Simpan Laporan PDF");
        fileChooser.setInitialFileName(
                "Laporan_ARAS_" + period.getPeriodName().replace(" ", "_") + ".pdf"
        );

        fileChooser.getExtensionFilters().add(
                new javafx.stage.FileChooser.ExtensionFilter(
                        "PDF Files", "*.pdf"
                )
        );

        java.io.File file = fileChooser.showSaveDialog(getScene().getWindow());

        if (file == null) {
            return;
        }

        try {
            ArasPdfExporter exporter = new ArasPdfExporter();
            exporter.export(resultList, period.getPeriodName(), file);

            showAlert("PDF berhasil disimpan di:\n" + file.getAbsolutePath());

        } catch (Exception e) {
            showAlert("Gagal membuat PDF: " + e.getMessage());
            e.printStackTrace();
        }
    }
    private String getKeterangan(double ki) {
        if (ki >= 0.90) {
            return "Sangat Baik";
        } else if (ki >= 0.80) {
            return "Baik";
        } else if (ki >= 0.70) {
            return "Cukup Baik";
        } else if (ki >= 0.50) {
            return "Tidak Baik";
        } else {
            return "Sangat Tidak Baik";
        }
    }

    private void createTable() {
        TableColumn<ArasResult, String> codeColumn =
                new TableColumn<>("Kode Pegawai");
        codeColumn.setCellValueFactory(
                new PropertyValueFactory<>("employeeCode")
        );

        TableColumn<ArasResult, String> nameColumn =
                new TableColumn<>("Nama Pegawai");
        nameColumn.setCellValueFactory(
                new PropertyValueFactory<>("employeeName")
        );

        TableColumn<ArasResult, Double> kiColumn =
                new TableColumn<>("Nilai Ki");
        kiColumn.setCellValueFactory(
                new PropertyValueFactory<>("ki")
        );
        TableColumn<ArasResult, Double> siColumn =
                new TableColumn<>("Nilai Si");

        siColumn.setCellValueFactory(
                new PropertyValueFactory<>("si")
        );

        siColumn.setCellFactory(column -> new TableCell<>() {
            private final DecimalFormat format =
                    new DecimalFormat("0.0000");

            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);

                if (empty || value == null) {
                    setText(null);
                } else {
                    setText(format.format(value));
                }
            }
        });
        kiColumn.setCellFactory(column -> new TableCell<>() {
            private final DecimalFormat format =
                    new DecimalFormat("0.0000");

            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);

                if (empty || value == null) {
                    setText(null);
                } else {
                    setText(format.format(value));
                }
            }
        });

        TableColumn<ArasResult, Integer> rankingColumn =
                new TableColumn<>("Peringkat");
        rankingColumn.setCellValueFactory(
                new PropertyValueFactory<>("ranking")
        );

        TableColumn<ArasResult, String> descriptionColumn =
                new TableColumn<>("Keterangan");
        descriptionColumn.setCellValueFactory(cellData ->
                new ReadOnlyStringWrapper(
                        getKeterangan(cellData.getValue().getKi())
                )
        );

        table.getColumns().addAll(
                codeColumn,
                nameColumn,
                siColumn,
                kiColumn,
                rankingColumn,
                descriptionColumn
        );

        table.setItems(resultList);
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );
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

    private void calculateAras() {
        AssessmentPeriod period = periodCombo.getValue();

        if (period == null) {
            showAlert("Pilih periode penilaian terlebih dahulu.");
            return;
        }

        try {
            resultList.setAll(
                    calculationService.calculate(period.getId())
            );

            showAlert("Perhitungan ARAS berhasil dilakukan.");

        } catch (SQLException | IllegalStateException e) {
            showAlert("Perhitungan gagal: " + e.getMessage());
        }
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
