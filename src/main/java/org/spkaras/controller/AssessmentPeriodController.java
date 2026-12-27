package org.spkaras.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.spkaras.model.AssessmentPeriod;
import org.spkaras.repository.AssessmentPeriodRepository;

import java.sql.SQLException;

public class AssessmentPeriodController extends VBox {

    private final AssessmentPeriodRepository repository =
            new AssessmentPeriodRepository();

    private final ObservableList<AssessmentPeriod> periodList =
            FXCollections.observableArrayList();

    private final TableView<AssessmentPeriod> table = new TableView<>();

    private final TextField periodNameField = new TextField();
    private final TextField workingDaysField = new TextField();

    private AssessmentPeriod selectedPeriod;

    public AssessmentPeriodController() {
        setSpacing(14);
        setPadding(new Insets(20));
        getStyleClass().add("view-panel");

        Label title = new Label("Pengelolaan Periode Penilaian");
        title.getStyleClass().add("section-title");

        periodNameField.setPromptText("Masukan Periode");
        workingDaysField.setPromptText("Masukan Jumlah Hari Kerja");

        Button saveButton = new Button("Simpan");
        saveButton.getStyleClass().add("btn-primary");
        Button updateButton = new Button("Ubah");
        Button deleteButton = new Button("Hapus");
        deleteButton.getStyleClass().add("btn-danger");
        Button clearButton = new Button("Bersihkan");
        Button refreshButton = new Button("Refresh");

        HBox form = new HBox(10,
                new Label("Nama Periode:"),
                periodNameField,
                new Label("Hari Kerja:"),
                workingDaysField
        );
        form.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        HBox buttons = new HBox(10,
                saveButton,
                updateButton,
                deleteButton,
                clearButton,
                refreshButton
        );

        createTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        saveButton.setOnAction(e -> savePeriod());
        updateButton.setOnAction(e -> updatePeriod());
        deleteButton.setOnAction(e -> deletePeriod());
        clearButton.setOnAction(e -> clearForm());
        refreshButton.setOnAction(e -> loadPeriods());

        table.setOnMouseClicked(e -> {
            selectedPeriod = table.getSelectionModel().getSelectedItem();

            if (selectedPeriod != null) {
                periodNameField.setText(selectedPeriod.getPeriodName());
                workingDaysField.setText(
                        String.valueOf(selectedPeriod.getWorkingDays())
                );
            }
        });

        getChildren().addAll(title, form, buttons, table);

        loadPeriods();
    }

    private void createTable() {
        TableColumn<AssessmentPeriod, Integer> idColumn =
                new TableColumn<>("ID");
        idColumn.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>("id")
        );

        TableColumn<AssessmentPeriod, String> nameColumn =
                new TableColumn<>("Nama Periode");
        nameColumn.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>("periodName")
        );

        TableColumn<AssessmentPeriod, Integer> daysColumn =
                new TableColumn<>("Hari Kerja");
        daysColumn.setCellValueFactory(
                new javafx.scene.control.cell.PropertyValueFactory<>("workingDays")
        );

        table.getColumns().addAll(idColumn, nameColumn, daysColumn);
        table.setItems(periodList);
        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );
    }

    private void savePeriod() {
        try {
            String name = periodNameField.getText().trim();
            int days = Integer.parseInt(workingDaysField.getText().trim());

            if (name.isEmpty() || days <= 0) {
                showAlert("Nama periode dan hari kerja harus valid.");
                return;
            }

            AssessmentPeriod period =
                    new AssessmentPeriod(0, name, days);

            repository.save(period);

            clearForm();
            loadPeriods();

            showAlert("Periode berhasil disimpan.");

        } catch (NumberFormatException e) {
            showAlert("Hari kerja harus berupa angka.");
        } catch (SQLException e) {
            showAlert("Gagal menyimpan periode: " + e.getMessage());
        }
    }

    private void updatePeriod() {
        if (selectedPeriod == null) {
            showAlert("Pilih periode yang ingin diubah.");
            return;
        }

        try {
            String name = periodNameField.getText().trim();
            int days = Integer.parseInt(workingDaysField.getText().trim());

            if (name.isEmpty() || days <= 0) {
                showAlert("Nama periode dan hari kerja harus valid.");
                return;
            }

            AssessmentPeriod period = new AssessmentPeriod(
                    selectedPeriod.getId(),
                    name,
                    days
            );

            repository.update(period);

            clearForm();
            loadPeriods();

            showAlert("Periode berhasil diperbarui.");

        } catch (NumberFormatException e) {
            showAlert("Hari kerja harus berupa angka.");
        } catch (SQLException e) {
            showAlert("Gagal mengubah periode: " + e.getMessage());
        }
    }

    private void deletePeriod() {
        if (selectedPeriod == null) {
            showAlert("Pilih periode yang ingin dihapus.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setHeaderText("Hapus periode '" + selectedPeriod.getPeriodName() + "'?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                repository.delete(selectedPeriod.getId());
                clearForm();
                loadPeriods();
                showAlert("Periode berhasil dihapus.");
            } catch (SQLException e) {
                showAlert("Gagal menghapus periode (pastikan tidak ada data penilaian terhubung): " + e.getMessage());
            }
        }
    }

    private void loadPeriods() {
        try {
            periodList.setAll(repository.findAll());
        } catch (SQLException e) {
            showAlert("Gagal memuat periode: " + e.getMessage());
        }
    }

    private void clearForm() {
        periodNameField.clear();
        workingDaysField.clear();
        selectedPeriod = null;
        table.getSelectionModel().clearSelection();
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
