package org.spkaras.controller;

import org.spkaras.model.Criteria;
import org.spkaras.model.Subcriteria;
import org.spkaras.repository.CriteriaRepository;
import org.spkaras.repository.SubcriteriaRepository;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.util.StringConverter;
import javafx.beans.property.ReadOnlyStringWrapper;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SubcriteriaController {

    private final SubcriteriaRepository repository =
            new SubcriteriaRepository();

    private final CriteriaRepository criteriaRepository =
            new CriteriaRepository();

    private final ObservableList<Subcriteria> subcriteriaData =
            FXCollections.observableArrayList();

    private final TableView<Subcriteria> table = new TableView<>();

    private final ComboBox<Criteria> filterCombo = new ComboBox<>();

    private final Map<Integer, String> criteriaNames = new HashMap<>();

    public Parent createView() {
        BorderPane root = new BorderPane();
        root.setPadding(new Insets(20));
        root.getStyleClass().add("view-panel");

        Label title = new Label("Pengelolaan Subkriteria ARAS");
        title.getStyleClass().add("section-title");

        Label description = new Label(
                "Kelola pemetaan nilai subkriteria untuk setiap kriteria."
        );
        description.getStyleClass().add("section-subtitle");

        filterCombo.setPromptText("Semua Kriteria");
        filterCombo.setPrefWidth(250);

        filterCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Criteria criteria) {
                return criteria == null ? "" :
                        criteria.getCode() + " - " + criteria.getName();
            }

            @Override
            public Criteria fromString(String string) {
                return null;
            }
        });

        filterCombo.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(Criteria criteria, boolean empty) {
                super.updateItem(criteria, empty);
                setText(empty || criteria == null ? null :
                        criteria.getCode() + " - " + criteria.getName());
            }
        });

        filterCombo.setOnAction(event -> filterSubcriteria());

        Label filterLabel = new Label("Filter Kriteria:");
        HBox filterBox = new HBox(10, filterLabel, filterCombo);
        filterBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        TableColumn<Subcriteria, Integer> idColumn =
                new TableColumn<>("ID");

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("id")
        );

        TableColumn<Subcriteria, String> criteriaColumn =
                new TableColumn<>("Kriteria");

        criteriaColumn.setCellValueFactory(cell -> {
            int criteriaId = cell.getValue().getCriteriaId();

            return new ReadOnlyStringWrapper(
                    criteriaNames.getOrDefault(
                            criteriaId, "Tidak diketahui"
                    )
            );
        });

        TableColumn<Subcriteria, String> labelColumn =
                new TableColumn<>("Label");

        labelColumn.setCellValueFactory(
                new PropertyValueFactory<>("label")
        );

        TableColumn<Subcriteria, Double> minColumn =
                new TableColumn<>("Nilai Minimum");

        minColumn.setCellValueFactory(
                new PropertyValueFactory<>("minValue")
        );

        minColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);

                setText(empty ? null :
                        value == null ? "-" : value.toString());
            }
        });

        TableColumn<Subcriteria, Double> maxColumn =
                new TableColumn<>("Nilai Maksimum");

        maxColumn.setCellValueFactory(
                new PropertyValueFactory<>("maxValue")
        );

        maxColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(Double value, boolean empty) {
                super.updateItem(value, empty);

                setText(empty ? null :
                        value == null ? "-" : value.toString());
            }
        });

        TableColumn<Subcriteria, Double> numericColumn =
                new TableColumn<>("Nilai Angka");

        numericColumn.setCellValueFactory(
                new PropertyValueFactory<>("numericValue")
        );

        table.getColumns().addAll(
                idColumn,
                criteriaColumn,
                labelColumn,
                minColumn,
                maxColumn,
                numericColumn
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        Button addButton = new Button("+ Tambah");
        addButton.getStyleClass().add("btn-primary");
        Button editButton = new Button("Edit Subkriteria");
        Button deleteButton = new Button("Hapus");
        deleteButton.getStyleClass().add("btn-danger");
        Button refreshButton = new Button("Refresh");

        addButton.setOnAction(event -> addSubcriteria());
        editButton.setOnAction(event -> editSubcriteria());
        deleteButton.setOnAction(event -> deleteSubcriteria());
        refreshButton.setOnAction(event -> loadSubcriteria());

        HBox buttons = new HBox(10, addButton, editButton, deleteButton, refreshButton);

        VBox content = new VBox(
                14,
                new VBox(4, title, description),
                filterBox,
                table,
                buttons
        );
        VBox.setVgrow(table, Priority.ALWAYS);

        root.setCenter(content);

        loadCriteria();
        loadSubcriteria();

        return root;
    }

    private void loadCriteria() {
        try {
            List<Criteria> criteriaList = criteriaRepository.findAll();

            criteriaNames.clear();

            for (Criteria criteria : criteriaList) {
                criteriaNames.put(
                        criteria.getId(),
                        criteria.getCode() + " - " + criteria.getName()
                );
            }

            filterCombo.setItems(
                    FXCollections.observableArrayList(criteriaList)
            );

            table.refresh();

        } catch (SQLException e) {
            showError("Gagal mengambil data kriteria: " + e.getMessage());
        }
    }

    private void loadSubcriteria() {
        try {
            List<Subcriteria> data = repository.findAll();

            subcriteriaData.setAll(data);
            table.setItems(subcriteriaData);

            filterCombo.getSelectionModel().clearSelection();
            filterSubcriteria();

        } catch (SQLException e) {
            showError("Gagal mengambil data subkriteria: " + e.getMessage());
        }
    }

    private void filterSubcriteria() {
        Criteria selected = filterCombo.getValue();

        if (selected == null) {
            table.setItems(subcriteriaData);
            return;
        }

        ObservableList<Subcriteria> filtered =
                FXCollections.observableArrayList();

        for (Subcriteria subcriteria : subcriteriaData) {
            if (subcriteria.getCriteriaId() == selected.getId()) {
                filtered.add(subcriteria);
            }
        }

        table.setItems(filtered);
    }

    private void addSubcriteria() {
        Criteria selectedCriteria = filterCombo.getValue();
        Dialog<Subcriteria> dialog = new Dialog<>();
        dialog.setTitle("Tambah Subkriteria");
        dialog.setHeaderText("Tambahkan pemetaan nilai subkriteria baru");

        ButtonType saveButton = new ButtonType("Simpan", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        ComboBox<Criteria> criteriaChoice = new ComboBox<>(filterCombo.getItems());
        criteriaChoice.setConverter(filterCombo.getConverter());
        if (selectedCriteria != null) {
            criteriaChoice.setValue(selectedCriteria);
        } else if (!criteriaChoice.getItems().isEmpty()) {
            criteriaChoice.getSelectionModel().selectFirst();
        }

        TextField labelField = new TextField();
        TextField minField = new TextField();
        TextField maxField = new TextField();
        TextField numericField = new TextField();

        VBox form = new VBox(10,
                new Label("Kriteria"), criteriaChoice,
                new Label("Label"), labelField,
                new Label("Nilai Minimum (opsional)"), minField,
                new Label("Nilai Maksimum (opsional)"), maxField,
                new Label("Nilai Angka"), numericField
        );
        form.setPadding(new Insets(15));
        dialog.getDialogPane().setContent(form);

        dialog.setResultConverter(button -> {
            if (button != saveButton) return null;
            try {
                Criteria c = criteriaChoice.getValue();
                String label = labelField.getText().trim();
                if (c == null || label.isEmpty()) {
                    showWarning("Kriteria dan label harus diisi.");
                    return null;
                }
                Double minVal = minField.getText().isBlank() ? null : Double.parseDouble(minField.getText().trim().replace(",", "."));
                Double maxVal = maxField.getText().isBlank() ? null : Double.parseDouble(maxField.getText().trim().replace(",", "."));
                double numVal = Double.parseDouble(numericField.getText().trim().replace(",", "."));
                return new Subcriteria(0, c.getId(), label, minVal, maxVal, numVal);
            } catch (NumberFormatException e) {
                showWarning("Nilai harus berupa angka valid.");
                return null;
            }
        });

        dialog.showAndWait().ifPresent(sc -> {
            try {
                repository.save(sc);
                loadSubcriteria();
                showInfo("Subkriteria berhasil ditambahkan.");
            } catch (SQLException e) {
                showError("Gagal menambahkan subkriteria: " + e.getMessage());
            }
        });
    }

    private void deleteSubcriteria() {
        Subcriteria selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showWarning("Pilih subkriteria yang ingin dihapus.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setHeaderText("Hapus subkriteria '" + selected.getLabel() + "'?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                repository.delete(selected.getId());
                loadSubcriteria();
                showInfo("Subkriteria berhasil dihapus.");
            } catch (SQLException e) {
                showError("Gagal menghapus subkriteria: " + e.getMessage());
            }
        }
    }

    private void editSubcriteria() {
        Subcriteria selected =
                table.getSelectionModel().getSelectedItem();

        if (selected == null) {
            showWarning("Pilih subkriteria yang ingin diubah.");
            return;
        }

        Dialog<Subcriteria> dialog = new Dialog<>();
        dialog.setTitle("Edit Subkriteria");
        dialog.setHeaderText(
                "Ubah subkriteria ID " + selected.getId()
        );

        ButtonType saveButton = new ButtonType(
                "Simpan",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton,
                ButtonType.CANCEL
        );

        TextField labelField =
                new TextField(selected.getLabel());

        TextField minField = new TextField(
                selected.getMinValue() == null
                        ? ""
                        : selected.getMinValue().toString()
        );

        TextField maxField = new TextField(
                selected.getMaxValue() == null
                        ? ""
                        : selected.getMaxValue().toString()
        );

        TextField numericField = new TextField(
                String.valueOf(selected.getNumericValue())
        );

        VBox form = new VBox(
                10,
                new Label("Label"),
                labelField,
                new Label("Nilai Minimum"),
                minField,
                new Label("Nilai Maksimum"),
                maxField,
                new Label("Nilai Angka"),
                numericField
        );

        form.setPadding(new Insets(15));
        dialog.getDialogPane().setContent(form);

        dialog.setResultConverter(button -> {
            if (button == saveButton) {
                try {
                    String label = labelField.getText().trim();

                    if (label.isEmpty()) {
                        showWarning("Label harus diisi.");
                        return null;
                    }

                    Double minValue = minField.getText().isBlank()
                            ? null
                            : Double.parseDouble(
                            minField.getText().trim().replace(",", ".")
                    );

                    Double maxValue = maxField.getText().isBlank()
                            ? null
                            : Double.parseDouble(
                            maxField.getText().trim().replace(",", ".")
                    );

                    double numericValue = Double.parseDouble(
                            numericField.getText().trim().replace(",", ".")
                    );

                    if (minValue != null && maxValue != null
                            && minValue > maxValue) {
                        showWarning(
                                "Nilai minimum tidak boleh melebihi maksimum."
                        );
                        return null;
                    }

                    return new Subcriteria(
                            selected.getId(),
                            selected.getCriteriaId(),
                            label,
                            minValue,
                            maxValue,
                            numericValue
                    );

                } catch (NumberFormatException e) {
                    showWarning("Nilai harus berupa angka yang valid.");
                    return null;
                }
            }

            return null;
        });

        dialog.showAndWait().ifPresent(subcriteria -> {
            try {
                repository.update(subcriteria);
                loadSubcriteria();
                showInfo("Subkriteria berhasil diperbarui.");

            } catch (SQLException e) {
                showError("Gagal memperbarui subkriteria: "
                        + e.getMessage());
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
