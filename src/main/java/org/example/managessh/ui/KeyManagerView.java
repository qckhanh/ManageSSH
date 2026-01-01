package org.example.managessh.ui;

import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import org.example.managessh.model.SshKey;

public class KeyManagerView extends BorderPane {

    public final TableView<SshKey> table = new TableView<>();
    public final Button createBtn = new Button("Create");
    public final Button deleteBtn = new Button("Delete");
    public final Button renameBtn = new Button("Rename");
    public final Button copyBtn   = new Button("Copy Public Key");

    public KeyManagerView() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        table.getColumns().addAll(
                col("Name", "name"),
                col("Type", "type"),
                col("Private Path", "privatePath"),
                col("Has Public", "hasPublic"),
                instructionsColumn()
        );

        HBox actions = new HBox(10, createBtn, renameBtn, deleteBtn, copyBtn);
        actions.setPadding(new Insets(10));

        setCenter(table);
        setBottom(actions);
    }

    private TableColumn<SshKey, ?> col(String title, String field) {
        TableColumn<SshKey, Object> c = new TableColumn<>(title);
        c.setCellValueFactory(new PropertyValueFactory<>(field));
        return c;
    }

    private TableColumn<SshKey, Void> instructionsColumn() {
        TableColumn<SshKey, Void> c = new TableColumn<>("Instructions");
        c.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Show");
            {
                btn.setOnAction(e -> {
                    SshKey k = getTableView().getItems().get(getIndex());
                    showInstructions(k);
                });
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(btn);
                }
            }
        });
        return c;
    }

    private void showInstructions(SshKey k) {
        Dialog<Void> d = new Dialog<>();
        d.setTitle("Add key to VPS");

        String pubPath = k.getPublicPath();

        // Inputs for user and host
        TextField userField = new TextField("root");
        TextField hostField = new TextField("your-vps");
        HBox userHostRow = new HBox(10, new Label("User:"), userField, new Label("Host:"), hostField);

        // Command areas that will update when inputs change
        TextArea sshCopyIdArea = new TextArea();
        sshCopyIdArea.setEditable(false);
        sshCopyIdArea.setWrapText(true);
        TextArea manualArea = new TextArea();
        manualArea.setEditable(false);
        manualArea.setWrapText(true);
        TextArea testLoginArea = new TextArea();
        testLoginArea.setEditable(false);
        testLoginArea.setWrapText(true);

        Runnable updateCommands = () -> {
            String userHost = userField.getText() + "@" + hostField.getText();
            String sshCopyId = "ssh-copy-id -i " + pubPath + " " + userHost;
            String manual = String.join("\n",
                    "cat " + pubPath + " | ssh " + userHost + " 'mkdir -p ~/.ssh && cat >> ~/.ssh/authorized_keys && chmod 700 ~/.ssh && chmod 600 ~/.ssh/authorized_keys'",
                    ""
            );
            String testLogin = String.join("\n",
                    "ssh -i " + k.getPrivatePath() + " " + userHost
            );
            sshCopyIdArea.setText(sshCopyId);
            manualArea.setText(manual);
            testLoginArea.setText(testLogin);
            // size hint
            sshCopyIdArea.setPrefRowCount(Math.min(4, sshCopyId.split("\n").length + 1));
            manualArea.setPrefRowCount(Math.min(8, manual.split("\n").length + 1));
            testLoginArea.setPrefRowCount(Math.min(3, testLogin.split("\n").length + 1));
        };
        // initialize and bind updates
        updateCommands.run();
        userField.textProperty().addListener((obs, o, n) -> updateCommands.run());
        hostField.textProperty().addListener((obs, o, n) -> updateCommands.run());

        Button copy1 = new Button("Copy");
        copy1.setOnAction(e -> {
            var clip = new javafx.scene.input.ClipboardContent();
            clip.putString(sshCopyIdArea.getText());
            javafx.scene.input.Clipboard.getSystemClipboard().setContent(clip);
        });
        Button copy2 = new Button("Copy");
        copy2.setOnAction(e -> {
            var clip = new javafx.scene.input.ClipboardContent();
            clip.putString(manualArea.getText());
            javafx.scene.input.Clipboard.getSystemClipboard().setContent(clip);
        });
        Button copy3 = new Button("Copy");
        copy3.setOnAction(e -> {
            var clip = new javafx.scene.input.ClipboardContent();
            clip.putString(testLoginArea.getText());
            javafx.scene.input.Clipboard.getSystemClipboard().setContent(clip);
        });

        HBox row1 = new HBox(10, sshCopyIdArea, copy1);
        HBox row2 = new HBox(10, manualArea, copy2);
        HBox row3 = new HBox(10, testLoginArea, copy3);

        Label step0 = new Label("0) Prerequisite: This key must have a public file (" + pubPath + ") and your VPS must allow SSH.");
        Label step1 = new Label("1) Use ssh-copy-id (run on your local machine):");
        Label step2 = new Label("2) If failed run the manual command (run on your local machine):");
        Label step3 = new Label("3) Test SSH login (run on your local machine):");

        VBox box = new VBox(10,
                userHostRow,
                step0,
                step1,
                row1,
                step2,
                row2,
                step3,
                row3
        );
        box.setPadding(new Insets(20));

        d.getDialogPane().setContent(box);
        d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        d.showAndWait();
    }

    private HBox copyableField(String text) {
        TextArea area = new TextArea(text);
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(Math.min(4, text.split("\n").length + 1));
        Button copy = new Button("Copy");
        copy.setOnAction(e -> {
            var clip = new javafx.scene.input.ClipboardContent();
            clip.putString(text);
            javafx.scene.input.Clipboard.getSystemClipboard().setContent(clip);
        });
        HBox h = new HBox(10, area, copy);
        h.setPrefHeight(Region.USE_COMPUTED_SIZE);
        return h;
    }

    /* ===== CREATE DIALOG ===== */
    public Dialog<SshKey> createDialog() {
        Dialog<SshKey> d = new Dialog<>();
        d.setTitle("Create SSH Key");

        TextField name = new TextField("id_ed25519_new");
        ComboBox<String> type = new ComboBox<>();
        type.getItems().addAll("ed25519", "rsa");
        type.setValue("ed25519");
        TextField comment = new TextField("managed-by-javafx");

        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(10);
        g.setPadding(new Insets(20));

        g.addRow(0, new Label("Name"), name);
        g.addRow(1, new Label("Type"), type);
        g.addRow(2, new Label("Comment"), comment);

        d.getDialogPane().setContent(g);
        d.getDialogPane().getButtonTypes()
                .addAll(ButtonType.OK, ButtonType.CANCEL);

        d.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            SshKey k = new SshKey();
            k.setName(name.getText());
            k.setType(type.getValue());
            return k;
        });
        return d;
    }
}

