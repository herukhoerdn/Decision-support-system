package org.spkaras.controller;

import org.spkaras.model.Employee;
import org.spkaras.repository.EmployeeRepository;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.text.Font;

import java.sql.SQLException;

public class EmployeeController {

    private final EmployeeRepository repository =
            new EmployeeRepository();

    private final TableView<Employee> table =
            new TableView<>();

    private final ObservableList<Employee> employees =
            FXCollections.observableArrayList();

    private Label totalLabel;

    public Parent createView() {

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(20));
        root.getStyleClass().add("view-panel");

        Label title = new Label("Kelola Data Pegawai");
        title.getStyleClass().add("section-title");

        Label subtitle = new Label(
                "Kelola data alternatif pegawai yang akan dinilai"
        );
        subtitle.getStyleClass().add("section-subtitle");

        VBox heading = new VBox(4, title, subtitle);

        Button addButton = new Button("+ Tambah Pegawai");
        Button editButton = new Button("Edit");
        Button deleteButton = new Button("Hapus");
        Button refreshButton = new Button("Refresh");

        addButton.getStyleClass().add("btn-primary");
        deleteButton.getStyleClass().add("btn-danger");

        addButton.setOnAction(e -> showForm(null));

        editButton.setOnAction(e -> editEmployee());

        deleteButton.setOnAction(e -> deleteEmployee());

        refreshButton.setOnAction(e -> loadEmployees());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox actions = new HBox(
                10, addButton, spacer,
                editButton, deleteButton, refreshButton
        );

        totalLabel = new Label("Total Pegawai: 0");
        totalLabel.getStyleClass().add("total-label");

        VBox top = new VBox(
                14, heading, actions, totalLabel
        );

        top.setPadding(new Insets(0, 0, 14, 0));

        // Tabel pegawai
        TableColumn<Employee, String> codeColumn =
                new TableColumn<>("Kode");

        codeColumn.setCellValueFactory(
                new PropertyValueFactory<>("code")
        );

        TableColumn<Employee, String> nameColumn =
                new TableColumn<>("Nama");

        nameColumn.setCellValueFactory(
                new PropertyValueFactory<>("initials")
        );

        TableColumn<Employee, String> positionColumn =
                new TableColumn<>("Jabatan");

        positionColumn.setCellValueFactory(
                new PropertyValueFactory<>("position")
        );

        TableColumn<Employee, String> statusColumn =
                new TableColumn<>("Status");

        statusColumn.setCellValueFactory(
                new PropertyValueFactory<>("employmentStatus")
        );

        table.getColumns().addAll(
                codeColumn,
                nameColumn,
                positionColumn,
                statusColumn
        );

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        table.setPlaceholder(
                new Label("Belum ada data pegawai")
        );

        root.setTop(top);
        root.setCenter(table);

        loadEmployees();

        return root;
    }

    private void loadEmployees() {

        try {
            employees.setAll(repository.findAll());

            table.setItems(employees);

            totalLabel.setText(
                    "Total Pegawai: " + employees.size()
            );

        } catch (SQLException e) {
            showError("Gagal mengambil data: " + e.getMessage());
        }
    }

    // Form tambah dan edit
    private void showForm(Employee employee) {

        boolean isEdit = employee != null;

        Dialog<Employee> dialog = new Dialog<>();

        dialog.setTitle(
                isEdit ? "Edit Pegawai" : "Tambah Pegawai"
        );

        dialog.setHeaderText(
                isEdit ? "Ubah informasi pegawai"
                        : "Masukkan informasi pegawai"
        );

        ButtonType saveButton = new ButtonType(
                "Simpan", ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButton, ButtonType.CANCEL
        );

        TextField codeField = new TextField();
        TextField nameField = new TextField();
        TextField positionField = new TextField();

        ComboBox<String> statusField = new ComboBox<>();
        statusField.getItems().addAll(
                "Aktif", "Tidak Aktif"
        );
        statusField.setValue("Aktif");

        codeField.setPromptText("Masukan Kode pegawai");
        nameField.setPromptText("Nama pegawai");
        positionField.setPromptText("Jabatan");

        if (isEdit) {
            codeField.setText(employee.getCode());
            nameField.setText(employee.getInitials());
            positionField.setText(employee.getPosition());
            statusField.setValue(
                    employee.getEmploymentStatus()
            );
        }

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(15));

        grid.addRow(0, new Label("Kode"), codeField);
        grid.addRow(1, new Label("Nama"), nameField);
        grid.addRow(2, new Label("Jabatan"), positionField);
        grid.addRow(3, new Label("Status"), statusField);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(button -> {

            if (button != saveButton) {
                return null;
            }

            String code = codeField.getText().trim();
            String name = nameField.getText().trim();
            String position = positionField.getText().trim();

            if (code.isEmpty()
                    || name.isEmpty()
                    || position.isEmpty()
                    || statusField.getValue() == null) {

                showError("Semua kolom wajib diisi.");
                return null;
            }

            int id = isEdit ? employee.getId() : 0;

            return new Employee(
                    id,
                    code,
                    name,
                    position,
                    statusField.getValue()
            );
        });

        dialog.showAndWait().ifPresent(result -> {

            try {

                if (isEdit) {
                    repository.update(result);
                    showInfo("Data pegawai berhasil diperbarui.");
                } else {
                    repository.save(result);
                    showInfo("Pegawai berhasil ditambahkan.");
                }

                loadEmployees();

            } catch (SQLException e) {
                showError(
                        "Gagal menyimpan data: " + e.getMessage()
                );
            }
        });
    }

    // Edit pegawai terpilih
    private void editEmployee() {

        Employee selected = table.getSelectionModel()
                .getSelectedItem();

        if (selected == null) {
            showError("Pilih pegawai yang ingin diedit.");
            return;
        }

        showForm(selected);
    }

    // Hapus pegawai terpilih
    private void deleteEmployee() {

        Employee selected = table.getSelectionModel()
                .getSelectedItem();

        if (selected == null) {
            showError("Pilih pegawai yang ingin dihapus.");
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle("Konfirmasi Hapus");
        confirmation.setHeaderText("Hapus data pegawai?");
        confirmation.setContentText(
                "Pegawai " + selected.getInitials()
                        + " akan dihapus."
        );

        confirmation.showAndWait().ifPresent(response -> {

            if (response == ButtonType.OK) {

                try {
                    repository.delete(selected.getId());
                    loadEmployees();

                    showInfo("Data pegawai berhasil dihapus.");

                } catch (SQLException e) {
                    showError(
                            "Gagal menghapus data: "
                                    + e.getMessage()
                    );
                }
            }
        });
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Terjadi Kesalahan");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Informasi");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
