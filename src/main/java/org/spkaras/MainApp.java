package org.spkaras;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.spkaras.controller.LoginController;
import org.spkaras.controller.MainLayoutController;
import org.spkaras.database.DatabaseInitializer;

import java.io.IOException;
import java.util.Objects;

public class MainApp extends Application {

    private Stage primaryStage;
    private Scene mainScene;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;

        DatabaseInitializer.initialize();

        mainScene = new Scene(loadLoginView(), 1200, 750);
        mainScene.getStylesheets().add(
                Objects.requireNonNull(
                        getClass().getResource("/css/app.css")
                ).toExternalForm()
        );

        primaryStage.setTitle("SPK ARAS - Penilaian Kinerja Pegawai");
        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(650);
        primaryStage.setScene(mainScene);
        primaryStage.show();
    }

    private Parent loadLoginView() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/login.fxml")
            );
            Parent root = loader.load();
            root.getStylesheets().add(
                    Objects.requireNonNull(
                            getClass().getResource("/css/login.css")
                    ).toExternalForm()
            );

            LoginController controller = loader.getController();
            controller.setOnLoginSuccess(this::showMainLayout);

            return root;
        } catch (IOException e) {
            throw new IllegalStateException("Gagal memuat halaman login.", e);
        }
    }

    private void showMainLayout() {
        MainLayoutController mainLayout =
                new MainLayoutController(this::showLogin);
        mainScene.setRoot(mainLayout);
    }

    private void showLogin() {
        mainScene.setRoot(loadLoginView());
    }

    public static void main(String[] args) {
        launch(args);
    }
}
