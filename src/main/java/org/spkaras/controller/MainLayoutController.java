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

        Menu menuPegawai = new Menu("DATA PEGAWAI");
        MenuItem itemPegawai = new MenuItem("Kelola Data Pegawai");
        itemPegawai.setOnAction(e -> showEmployees());
        menuPegawai.getItems().add(itemPegawai);

        Menu menuPeriode = new Menu("DATA PERIODE");
        MenuItem itemPeriode = new MenuItem("Kelola Data Periode");
        itemPeriode.setOnAction(e -> showPeriods());
        menuPeriode.getItems().add(itemPeriode);

        Menu menuKriteria = new Menu("DATA KRITERIA");
        MenuItem itemKriteria = new MenuItem("Kelola Data Kriteria");
        MenuItem itemSubcriteria = new MenuItem("Kelola Data Sub-Kriteria");

        itemKriteria.setOnAction(e -> showCriteria());
        itemSubcriteria.setOnAction(e -> showSubcriteria());

        menuKriteria.getItems().addAll(
                itemKriteria,
                itemSubcriteria
        );

        Menu menuInput = new Menu("INPUT PENILAIAN");

        MenuItem itemDailyAttendance = new MenuItem("C1 - Absensi Harian & Rekap");
        MenuItem itemTechSkill = new MenuItem("C2 - Kemampuan Teknis");
        MenuItem itemAssessment = new MenuItem("C3 & C4 - Kedisiplinan & Pelayanan");
        MenuItem itemTeamwork = new MenuItem("C5 - Kerja Sama Tim & Kegiatan");

        itemDailyAttendance.setOnAction(e -> showAttendance());
        itemTechSkill.setOnAction(e -> showTechnicalSkills());
        itemAssessment.setOnAction(e -> showAssessments());
        itemTeamwork.setOnAction(e -> showTeamwork());

        menuInput.getItems().addAll(
                itemDailyAttendance,
                itemTechSkill,
                itemAssessment,
                itemTeamwork
        );

        Menu menuProses = new Menu("PROSES ARAS");

        MenuItem itemProcessing = new MenuItem("Pengolahan Data");
        MenuItem itemAras = new MenuItem("Perhitungan & Hasil ARAS");

        itemProcessing.setOnAction(e -> showDataProcessing());
        itemAras.setOnAction(e -> showAras());

        menuProses.getItems().addAll(
                itemProcessing,
                new SeparatorMenuItem(),
                itemAras
        );

        Menu menuKeluar = new Menu("KELUAR");
        MenuItem itemKeluar = new MenuItem("Logout");
        itemKeluar.setOnAction(e -> onLogout.run());
        menuKeluar.getItems().add(itemKeluar);

        menuBar.getMenus().addAll(
                menuPegawai,
                menuPeriode,
                menuKriteria,
                menuInput,
                menuProses,
                menuKeluar
        );

        Button homeButton = new Button("HOME");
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
                    getClass().getResourceAsStream("/images/logo_spk_aras.png")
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
                "Data Absensi Harian & Rekap C1",
                new DailyAttendanceController()
        );
    }

    private void showTechnicalSkills() {
        setContent(
                "Penilaian Kemampuan Teknis (C2)",
                new TechnicalSkillController()
        );
    }

    private void showAssessments() {
        setContent(
                "Penilaian Kedisiplinan & Kualitas Pelayanan",
                new PerformanceAssessmentController()
        );
    }

    private void showTeamwork() {
        setContent(
                "Kerja Sama Tim & Kegiatan Sosial (C5)",
                new TeamworkController()
        );
    }

    private void showDataProcessing() {
        setContent(
                "Pengolahan Data",
                new DataProcessingController()
        );
    }

    private void showAras() {
        setContent(
                "Perhitungan & Hasil Metode ARAS",
                new ArasCalculationController()
        );
    }
}
