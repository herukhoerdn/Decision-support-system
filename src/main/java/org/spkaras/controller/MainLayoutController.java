package org.spkaras.controller;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.paint.Color;

public class MainLayoutController extends BorderPane {

    private final BorderPane contentArea = new BorderPane();

    public MainLayoutController(Runnable onLogout) {

        getStyleClass().add("content-container");

        createMenuBar(onLogout);

        setCenter(contentArea);

        showDashboard();
    }

    private void createMenuBar(Runnable onLogout) {

        MenuBar menuBar = new MenuBar();

        Menu menuPegawai = new Menu("Data Pegawai");
        MenuItem itemPegawai = new MenuItem("Kelola Data Pegawai");
        itemPegawai.setOnAction(e -> showEmployees());
        menuPegawai.getItems().add(itemPegawai);

        Menu menuPeriode = new Menu("Data Periode");
        MenuItem itemPeriode = new MenuItem("Kelola Data Periode");
        itemPeriode.setOnAction(e -> showPeriods());
        menuPeriode.getItems().add(itemPeriode);

        Menu menuKriteria = new Menu("Data Kriteria");
        MenuItem itemKriteria = new MenuItem("Kelola Data Kriteria");
        MenuItem itemSubcriteria = new MenuItem("Kelola Data Sub-Kriteria");

        itemKriteria.setOnAction(e -> showCriteria());
        itemSubcriteria.setOnAction(e -> showSubcriteria());

        menuKriteria.getItems().addAll(
                itemKriteria,
                itemSubcriteria
        );

        Menu menuProses = new Menu("Proses Metode");

        MenuItem itemAttendance = new MenuItem("Data Kehadiran");
        MenuItem itemAssessment = new MenuItem("Penilaian Kinerja Pegawai");
        MenuItem itemAras = new MenuItem("Hasil Perhitungan ARAS");

        itemAttendance.setOnAction(e -> showAttendance());
        itemAssessment.setOnAction(e -> showAssessments());
        itemAras.setOnAction(e -> showAras());

        menuProses.getItems().addAll(
                itemAttendance,
                itemAssessment,
                new SeparatorMenuItem(),
                itemAras
        );

        Menu menuKeluar = new Menu("Keluar");
        MenuItem itemKeluar = new MenuItem("Logout");
        itemKeluar.setOnAction(e -> onLogout.run());
        menuKeluar.getItems().add(itemKeluar);

        menuBar.getMenus().addAll(
                menuPegawai,
                menuPeriode,
                menuKriteria,
                menuProses,
                menuKeluar
        );

        Button homeButton = new Button("Home");
        homeButton.setOnAction(e -> showDashboard());
        homeButton.getStyleClass().add("home-button");

        HBox topBar = new HBox(menuBar, homeButton);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.getStyleClass().add("top-bar");

        HBox.setHgrow(menuBar, Priority.ALWAYS);

        setTop(topBar);

    }

    private void setContent(String title, Node view) {

        Label pageTitle = new Label(title);
        pageTitle.getStyleClass().add("page-title");

        VBox container = new VBox(16);
        container.setPadding(new Insets(24));
        container.getStyleClass().add("content-container");

        VBox.setVgrow(view, Priority.ALWAYS);

        container.getChildren().addAll(
                pageTitle,
                view
        );

        contentArea.setCenter(container);
    }

    private void showDashboard() {

        VBox dashboard = new VBox(18);
        dashboard.setAlignment(Pos.CENTER);
        dashboard.setPadding(new Insets(35));

        try {
            Image logo = new Image(
                    getClass().getResourceAsStream(
                            "/images/logo_spk_aras.png"
                    )
            );

            ImageView logoView = new ImageView(logo);
            logoView.setFitWidth(250);
            logoView.setFitHeight(250);
            logoView.setPreserveRatio(true);

            dashboard.getChildren().add(logoView);

        } catch (Exception e) {
            Label logoPlaceholder = new Label("SPK ARAS");
            logoPlaceholder.setFont(Font.font(
                    "Arial",
                    FontWeight.BOLD,
                    48
            ));
            dashboard.getChildren().add(logoPlaceholder);
        }

        Label title = new Label(
                "SISTEM PENDUKUNG KEPUTUSAN PENILAIAN KINERJA"
        );
        title.getStyleClass().add("dashboard-title");
        title.setWrapText(true);
        title.setAlignment(Pos.CENTER);
        title.setMaxWidth(850);

        Label subtitle = new Label(
                "PEGAWAI KELURAHAN MUNJULJAYA PURWAKARTA"
        );
        subtitle.getStyleClass().add("dashboard-subtitle");

        Label method = new Label(
                "MENGGUNAKAN METODE ADDITIVE RATIO ASSESSMENT (ARAS)"
        );
        method.getStyleClass().add("dashboard-method");
        method.setWrapText(true);
        method.setAlignment(Pos.CENTER);

        dashboard.getChildren().addAll(
                title,
                subtitle,
                method
        );

        contentArea.setCenter(dashboard);
    }

    private void showEmployees() {
        setContent(
                "Data Pegawai",
                new EmployeeController().createView()
        );
    }

    private void showPeriods() {
        setContent(
                "Data Periode",
                new AssessmentPeriodController()
        );
    }

    private void showCriteria() {
        setContent(
                "Data Kriteria",
                new CriteriaController().createView()
        );
    }

    private void showSubcriteria() {
        setContent(
                "Data Sub-Kriteria",
                new SubcriteriaController().createView()
        );
    }

    private void showAttendance() {
        setContent(
                "Data Kehadiran",
                new AttendanceController()
        );
    }

    private void showAssessments() {
        setContent(
                "Penilaian Kinerja Pegawai",
                new PerformanceAssessmentController()
        );
    }

    private void showAras() {
        setContent(
                "Hasil Perhitungan ARAS",
                new ArasCalculationController()
        );
    }
}
