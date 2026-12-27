package org.spkaras.controller;

import org.spkaras.model.Criteria;
import org.spkaras.repository.CriteriaRepository;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.List;

public class CriteriaController {

    private final CriteriaRepository repository = new CriteriaRepository();

    private final ObservableList<Criteria> criteriaData =
            FXCollections.observableArrayList();

    private final TableView<Criteria> table = new TableView<>();
    private final Label totalWeightLabel = new Label("Total Bobot: 0.000");

    public Parent createView() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(20));
        root.getStyleClass().add("view-panel");

        Label title = new Label("Pengelolaan Kriteria ARAS");
        title.getStyleClass().add("section-title");

        Label description = new Label(
                "Kelola nama, jenis, bobot, dan sumber data kriteria."
        );
        description.getStyleClass().add("section-subtitle");

        VBox header = new VBox(4, title, description);

        TableColumn<Criteria, String> codeColumn =
                new TableColumn<>("Kode");

        codeColumn.setCellValueFactory(
                new PropertyValueFactory<>("code")
        );

        TableColumn<Criteria, String> nameColumn =
                new TableColumn<>("Nama Kriteria");

        nameColumn.setCellValueFactory(
                new PropertyValueFactory<>("name")
        );

        TableColumn<Criteria, String> typeColumn =
                new TableColumn<>("Jenis");

        typeColumn.setCellValueFactory(
                new PropertyValueFactory<>("type")
        );
        TableColumn<Criteria, Double> weightColumn =
                new TableColumn<>("Bobot");

        weightColumn.setCellValueFactory(
                new PropertyValueFactory<>("weight")
        );

        weightColumn.setCellFactory(column -> new TableCell<Criteria, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(String.format(java.util.Locale.US, "%.3f", item));
                }
            }
        });
        TableColumn<Criteria, String> sourceColumn =
                new TableColumn<>("Sumber Data");

        sourceColumn.setCellValueFactory(
                new PropertyValueFactory<>("dataSource")
        );

        table.getColumns().addAll(
                codeColumn,
                nameColumn,
                typeColumn,
                weightColumn,
                sourceColumn
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        Button editButton = new Button("Edit Kriteria");
        editButton.getStyleClass().add("btn-primary");
        Button resetRocButton = new Button("Reset Bobot ROC");
        resetRocButton.getStyleClass().add("btn-teal");
        Button refreshButton = new Button("Refresh");

        editButton.setOnAction(event -> editCriteria());
        resetRocButton.setOnAction(event -> resetRocWeights());
        refreshButton.setOnAction(event -> loadCriteria());

        totalWeightLabel.getStyleClass().add("total-label");
        HBox buttons = new HBox(10, editButton, resetRocButton, refreshButton, totalWeightLabel);
        buttons.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        VBox content = new VBox(14, header, table, buttons);
        VBox.setVgrow(table, javafx.scene.layout.Priority.ALWAYS);

        root.setCenter(content);

        loadCriteria();

        return root;
    }

    private void loadCriteria() {
        try {
            List<Criteria> criteriaList = repository.findAll();

            criteriaData.setAll(criteriaList);
            table.setItems(criteriaData);

            double total = criteriaList.stream().mapToDouble(Criteria::getWeight).sum();
            totalWeightLabel.setText(String.format(java.util.Locale.US, "Total Bobot: %.3f", total));

        } catch (SQLException e) {
            showError("Gagal mengambil data kriteria: " + e.getMessage());
        }
    }

    private void resetRocWeights() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setHeaderText("Reset bobot ROC ?");
        confirm.setContentText("C1=0.457, C2=0.257, C3=0.156, C4=0.090, C5=0.040 (Total = 1.000, semua Benefit).");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }
        try {
            double[] weights = org.spkaras.service.DataProcessingService.getExcelRocWeights();
            List<String> codes = List.of("C1", "C2", "C3", "C4", "C5");
            for (int i = 0; i < codes.size(); i++) {
                Criteria c = repository.findByCode(codes.get(i));
                if (c != null) {
                    repository.update(new Criteria(
                            c.getId(), c.getCode(), c.getName(), "Benefit", weights[i], c.getDataSource()
                    ));
                }
            }
            loadCriteria();
            showInfo("Bobot ROC berhasil direset");
        } catch (SQLException e) {
            showError("Gagal mereset bobot ROC: " + e.getMessage());
        }
    }

    private void editCriteria() {
        Criteria selected = table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showWarning("Pilih kriteria yang ingin diubah.");
            return;
        }

        Dialog<Criteria> dialog = new Dialog<>();
        dialog.setTitle("Edit Kriteria");
        dialog.setHeaderText("Ubah data " + selected.getCode());

        ButtonType saveButton = new ButtonType(
                "Simpan",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton,
                ButtonType.CANCEL
        );

        TextField nameField = new TextField(selected.getName());

        ComboBox<String> typeField = new ComboBox<>(
                FXCollections.observableArrayList("Benefit", "Cost")
        );
        typeField.setValue(selected.getType());

        TextField weightField = new TextField(
                String.valueOf(selected.getWeight())
        );

        TextField sourceField = new TextField(selected.getDataSource());

        VBox form = new VBox(
                10,
                new Label("Nama Kriteria"),
                nameField,
                new Label("Jenis Kriteria"),
                typeField,
                new Label("Bobot"),
                weightField,
                new Label("Sumber Data"),
                sourceField
        );

        form.setPadding(new Insets(15));
        dialog.getDialogPane().setContent(form);

        dialog.setResultConverter(button -> {
            if (button == saveButton) {
                try {
                    String name = nameField.getText().trim();
                    String type = typeField.getValue();
                    String source = sourceField.getText().trim();
                    double weight = Double.parseDouble(
                            weightField.getText().trim().replace(",", ".")
                    );

                    if (name.isEmpty() || source.isEmpty() || type == null) {
                        showWarning("Semua kolom harus diisi.");
                        return null;
                    }

                    if (weight <= 0 || weight > 1) {
                        showWarning("Bobot harus lebih dari 0 dan maksimal 1.");
                        return null;
                    }

                    return new Criteria(
                            selected.getId(),
                            selected.getCode(),
                            name,
                            type,
                            weight,
                            source
                    );

                } catch (NumberFormatException e) {
                    showWarning("Bobot harus berupa angka.");
                    return null;
                }
            }

            return null;
        });

        dialog.showAndWait().ifPresent(criteria -> {
            try {
                repository.update(criteria);
                loadCriteria();
                showInfo("Data kriteria berhasil diperbarui.");

            } catch (SQLException e) {
                showError("Gagal memperbarui kriteria: " + e.getMessage());
            }
        });
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showWarning(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
