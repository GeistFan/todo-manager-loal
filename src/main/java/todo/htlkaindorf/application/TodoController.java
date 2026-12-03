package todo.htlkaindorf.application;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import todo.htlkaindorf.application.beans.*;
import todo.htlkaindorf.application.bl.TodoManagerLogic;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

public class TodoController {

    @FXML private ListView<TodoTask> listView;
    @FXML private TextField titleField;
    @FXML private TextArea descArea;
    @FXML private DatePicker datePicker;
    @FXML private ComboBox<String> prioComboBox;
    @FXML private ComboBox<String> filterComboBox;
    @FXML private ComboBox<String> stateComboBox;

    private TodoManagerLogic logic;
    private boolean isUpdatingComboBox = false;

    @FXML
    public void initialize() {
        logic = new TodoManagerLogic();
        listView.setItems(logic.getTasks());

        prioComboBox.getItems().addAll("HOCH", "MITTEL", "NIEDRIG");
        prioComboBox.setValue("MITTEL");

        filterComboBox.getItems().addAll("ALLE", "OFFEN", "IN_BEARBEITUNG", "PAUSIERT", "ERLEDIGT");
        filterComboBox.setValue("ALLE");

//        stateComboBox.getItems().addAll("OFFEN", "IN_BEARBEITUNG", "ERLEDIGT");
//        stateComboBox.setValue("OFFEN");

        listView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selectedTask) -> {
            updateStateComboBox(selectedTask);
        });

        datePicker.setValue(LocalDate.now());

        // Versuche letzten Save zu laden, falls vorhanden
        String appDataPath = System.getenv("APPDATA");

        if (appDataPath == null) {
            showCriticalError("The AppData Folder was not found!");
        }

        Path saveDirectory = Paths.get(appDataPath, "TodoManager");
        Path saveFile = saveDirectory.resolve("todos.ser");

        try {
            if (Files.notExists(saveDirectory)) {
                Files.createDirectories(saveDirectory);
            }

            if (Files.exists(saveFile)) {
                logic.loadAutomatic(saveFile.toFile());
            } else {
                Files.createFile(saveFile);
            }

            logic.filterByStatus("ALLE");

        } catch (IOException e) {
            showCriticalError("Error at generating file " + e.getMessage());
        } catch (Exception e) {
            showCriticalError("General error: " + e.getMessage());
        }

        listView.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.windowProperty().addListener((obsWindow, oldWindow, newWindow) -> {
                    if (newWindow != null) {
                        newWindow.setOnCloseRequest(event -> {
                            onSave(); // Ruft deine bestehende Speicher-Methode auf!
                        });
                    }
                });
            }
        });

        listView.setCellFactory(param -> new ListCell<TodoTask>() {
            @Override
            protected void updateItem(TodoTask task, boolean empty) {
                super.updateItem(task, empty);

                // Wichtig: Style und Text zurücksetzen
                setStyle("");
                setText(null);

                if (empty || task == null) {
                    return;
                }

                setText(task.toString());

                String status = (task.getState() != null) ? task.getState().getStatusName() : "";

                // 1. Wenn fertig ("ERLEDIGT"): Starkes Blau mit weißer Schrift (damit man es gut lesen kann)
                if ("ERLEDIGT".equals(status)) {
                    setStyle("-fx-background-color: #007bff; -fx-text-fill: white; -fx-font-weight: bold;");
                    return;
                }

                // 2. Solange nicht fertig: Farbe nach Priorität
                String prio = task.getPrioritaet();
                if (prio != null) {
                    switch (prio) {
                        case "HOCH":
                            // Rot
                            setStyle("-fx-background-color: #f8d7da; -fx-text-fill: #721c24;");
                            break;
                        case "MITTEL":
                            // Gelb
                            setStyle("-fx-background-color: #fff3cd; -fx-text-fill: #856404;");
                            break;
                        case "NIEDRIG":
                            // Grün
                            setStyle("-fx-background-color: #d4edda; -fx-text-fill: #155724;");
                            break;
                    }
                }
            }
        });

    }

    private void showCriticalError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Critical Error");
        alert.setHeaderText("The Program can't be run");
        alert.setContentText(message);
        alert.showAndWait();
        Platform.exit();
        System.exit(1);
    }

    private void updateStateComboBox(TodoTask task) {
        isUpdatingComboBox = true;
        stateComboBox.getItems().clear();
        if (task == null) return;

        TaskState currentState = task.getState();

        stateComboBox.getItems().addAll("OFFEN", "IN_BEARBEITUNG", "ERLEDIGT");

        stateComboBox.setValue(task.getState().getStatusName());

        isUpdatingComboBox = false;
    }

    @FXML
    protected void onChangeState() {
        if (isUpdatingComboBox) return;

        TodoTask selectedTask = listView.getSelectionModel().getSelectedItem();
        String targetState = stateComboBox.getValue();

        if (selectedTask != null && targetState != null) {
            switch (targetState) {
                case "OFFEN":
                    selectedTask.setState(new OpenState());
                    break;
                case "IN_BEARBEITUNG":
                    selectedTask.setState(new InProgressState());
                    break;
                case "PAUSIERT":
                    selectedTask.setState(new PausedState());
                    break;
                case "ERLEDIGT":
                    selectedTask.setState(new FinishedState());
                    break;
            }

            listView.refresh();

            updateStateComboBox(selectedTask);
        }
    }

    @FXML
    protected void onAddTodo() {
        logic.addTask(titleField.getText(), descArea.getText(), prioComboBox.getValue(), datePicker.getValue());
        titleField.clear();
        descArea.clear();
    }

    @FXML
    protected void onDeleteTodo() {
        logic.removeTask(listView.getSelectionModel().getSelectedItem());
    }

    @FXML
    protected void onNextState() {
        TodoTask selected = listView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            selected.nextState();
            listView.refresh();
        }
    }

    @FXML
    protected void onPauseState() {
        TodoTask selected = listView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            selected.pauseState();
            listView.refresh();
        }
    }

    @FXML
    protected void onFilterChanged() {
        String selectedFilter = filterComboBox.getValue();
        logic.filterByStatus(selectedFilter);
    }

    protected void onSave() {
        String appDataPath = System.getenv("APPDATA");

        if (appDataPath == null) {
            showCriticalError("The AppData Folder was not found!");
        }

        Path saveDirectory = Paths.get(appDataPath, "TodoManager");
        Path saveFile = saveDirectory.resolve("todos.ser");

        logic.saveAutomatic(saveFile.toFile());
    }

    @FXML
    protected void showAbout() throws IOException {
        FXMLLoader loader = new FXMLLoader(TodoApplication.class.getResource("about-view.fxml"));
        Parent root = loader.load();

        Stage aboutStage = new Stage();
        aboutStage.setTitle("Über TodoManager");
        aboutStage.setScene(new Scene(root));

        aboutStage.show();
    }
}