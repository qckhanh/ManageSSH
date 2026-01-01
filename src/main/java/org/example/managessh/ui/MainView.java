package org.example.managessh.ui;

import javafx.collections.*;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import org.example.managessh.model.SshHost;
import org.example.managessh.service.SshKeyService;
import org.example.managessh.model.SshKey;

import java.io.IOException;

public class MainView extends BorderPane {

    public final TableView<SshHost> table = new TableView<>();
    public final Button addBtn = new Button("Add");
    public final Button editBtn = new Button("Edit");
    public final Button deleteBtn = new Button("Delete");
    public final Button saveBtn = new Button("Save");

    public MainView() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        table.getColumns().addAll(
                // clearer labels
                col("Alias", "alias"),
                col("Host", "hostName"),
                col("User", "user"),
                col("Port", "port"),
                col("Key File", "identityFile"),
                loginColumn()
        );

        HBox bottom = new HBox(10, addBtn, editBtn, deleteBtn, saveBtn);
        bottom.setPadding(new Insets(10));

        setCenter(table);
        setBottom(bottom);
    }

    private TableColumn<SshHost, ?> col(String title, String field) {
        TableColumn<SshHost, Object> c = new TableColumn<>(title);
        c.setCellValueFactory(new PropertyValueFactory<>(field));
        return c;
    }

    /* ===== Add Dialog ===== */

    public void bindAddAction(ObservableList<SshHost> data) {
        addBtn.setOnAction(e -> {
            Dialog<SshHost> dialog = hostDialog(null);
            dialog.showAndWait().ifPresent(data::add);
        });
    }

    public void bindEditDeleteActions(ObservableList<SshHost> data) {
        // Edit selected row
        editBtn.setOnAction(e -> {
            SshHost selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            Dialog<SshHost> dialog = hostDialog(selected);
            dialog.showAndWait().ifPresent(updated -> {
                int idx = data.indexOf(selected);
                if (idx >= 0) data.set(idx, updated);
            });
        });
        // Delete selected row
        deleteBtn.setOnAction(e -> {
            SshHost selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            data.remove(selected);
        });
    }

    public Dialog<SshHost> hostDialog(SshHost existing) {
        Dialog<SshHost> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Add SSH Host" : "Edit SSH Host");

        TextField alias = new TextField(existing == null ? "" : existing.getAlias());
        TextField host = new TextField(existing == null ? "" : existing.getHostName());
        TextField user = new TextField(existing == null ? "" : existing.getUser());
        TextField port = new TextField(existing == null ? "22" : String.valueOf(existing.getPort()));

        // Key selection: editable combo box populated from ~/.ssh keys
        ComboBox<String> keySelect = new ComboBox<>();
        keySelect.setEditable(true); // allow manual input if needed
        try {
            SshKeyService svc = new SshKeyService();
            ObservableList<String> privPaths = FXCollections.observableArrayList();
            for (SshKey k : svc.listKeys()) privPaths.add(k.getPrivatePath());
            keySelect.setItems(privPaths);
        } catch (Exception ex) {
            // fallback: keep it empty; user can type
        }
        if (existing != null && existing.getIdentityFile() != null) {
            keySelect.setValue(existing.getIdentityFile());
        }

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));

        grid.addRow(0, new Label("Alias"), alias);
        grid.addRow(1, new Label("Host"), host);
        grid.addRow(2, new Label("User"), user);
        grid.addRow(3, new Label("Port"), port);
        grid.addRow(4, new Label("Key File"), keySelect);

        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes()
                .addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(btn -> {
            if (btn != ButtonType.OK) return null;
            SshHost h = new SshHost();
            h.setAlias(alias.getText());
            h.setHostName(host.getText());
            h.setUser(user.getText());
            try { h.setPort(Integer.parseInt(port.getText())); }
            catch (NumberFormatException ex) { h.setPort(22); }
            h.setIdentityFile(keySelect.getEditor().getText());
            return h;
        });
        return dialog;
    }

    private TableColumn<SshHost, Void> loginColumn() {
        TableColumn<SshHost, Void> c = new TableColumn<>("Login");
        c.setCellFactory(col -> new TableCell<>() {
            private final Button btn = new Button("Login");
            {
                btn.setOnAction(e -> {
                    SshHost h = getTableView().getItems().get(getIndex());
                    if (h == null) return;
                    if (!confirm("Open terminal and login to '" + h.getAlias() + "' (" + h.getUser() + "@" + h.getHostName() + ")?")) return;
                    try { openTerminalSsh(h); }
                    catch (Exception ex) { new Alert(Alert.AlertType.ERROR, ex.getMessage()).show(); }
                });
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
        return c;
    }

    private boolean confirm(String msg) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, msg, ButtonType.OK, ButtonType.CANCEL);
        a.setHeaderText(null);
        var res = a.showAndWait();
        return res.isPresent() && res.get() == ButtonType.OK;
    }

    private void openTerminalSsh(SshHost h) throws IOException {
        String portPart = h.getPort() > 0 ? (" -p " + h.getPort()) : "";
        String keyPart = (h.getIdentityFile() != null && !h.getIdentityFile().isBlank()) ? (" -i '" + h.getIdentityFile() + "'") : "";
        String cmd = "ssh" + keyPart + " " + h.getUser() + "@" + h.getHostName() + portPart;

        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("mac")) {
            // Open macOS Terminal and run ssh
            String script = "tell application \"Terminal\" to do script \"" + cmd.replace("\"", "\\\"") + "\"";
            new ProcessBuilder("osascript", "-e", script).start();
        } else if (os.contains("win")) {
            // Windows: open cmd and run ssh (if available)
            new ProcessBuilder("cmd", "/c", "start", "cmd", "/k", cmd).start();
        } else {
            // Linux/others: try gnome-terminal; fallback to xterm; else run ssh directly
            try {
                new ProcessBuilder("gnome-terminal", "--", "bash", "-lc", cmd).start();
            } catch (IOException ex1) {
                try { new ProcessBuilder("xterm", "-e", cmd).start(); }
                catch (IOException ex2) { new ProcessBuilder("bash", "-lc", cmd).inheritIO().start(); }
            }
        }
    }
}