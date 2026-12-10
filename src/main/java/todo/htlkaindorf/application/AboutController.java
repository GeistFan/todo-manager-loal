package todo.htlkaindorf.application;

import javafx.application.HostServices;
import javafx.fxml.FXML;
import javafx.stage.Stage;
import lombok.Data;

import java.awt.*;
import java.net.URI;

@Data
public class AboutController {
    private Stage stage;

    private static final String GITHUB_URL = "https://github.com/GeistFan/todo-manager-loal";

    private HostServices hostServices;

    @FXML
    protected void onClose() {
        if (stage != null) {
            stage.close();
        }
    }

    @FXML
    protected void onOpenGithub() {
        try {
            if (hostServices != null) {
                hostServices.showDocument(GITHUB_URL);
            } else if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(GITHUB_URL));
            }
        } catch (Exception e) {
            System.err.println("Konnte GitHub-Link nicht öffnen:");
            e.printStackTrace();
        }
    }
}
