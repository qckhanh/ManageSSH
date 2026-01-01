package org.example.managessh;

import javafx.application.Application;
import javafx.collections.FXCollections;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.example.managessh.service.SshConfigService;
import org.example.managessh.service.SshKeyService;
import org.example.managessh.ui.KeyManagerView;
import org.example.managessh.ui.MainView;


import java.nio.file.Path;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {

        /* ===== SSH CONFIG TAB ===== */
        Path configPath = Path.of(System.getProperty("user.home"), ".ssh", "config");
        SshConfigService cfgService = new SshConfigService(configPath);
        MainView configView = new MainView();
        var hostData = FXCollections.observableArrayList(cfgService.load());
        configView.table.setItems(hostData);

        // Add
        configView.addBtn.setOnAction(e -> {
            Dialog<org.example.managessh.model.SshHost> dialog = configView.hostDialog(null);
            dialog.showAndWait().ifPresent(newHost -> {
                if (!confirm("Add SSH host '" + newHost.getAlias() + "' and save to config?")) return;
                hostData.add(newHost);
                try { cfgService.save(hostData); }
                catch (Exception ex) { error(ex); }
            });
        });
        // Edit
        configView.editBtn.setOnAction(e -> {
            var selected = configView.table.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            Dialog<org.example.managessh.model.SshHost> dialog = configView.hostDialog(selected);
            dialog.showAndWait().ifPresent(updated -> {
                if (!confirm("Update SSH host '" + selected.getAlias() + "' and save to config?")) return;
                int idx = hostData.indexOf(selected);
                if (idx >= 0) hostData.set(idx, updated);
                try { cfgService.save(hostData); }
                catch (Exception ex) { error(ex); }
            });
        });
        // Delete
        configView.deleteBtn.setOnAction(e -> {
            var selected = configView.table.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            if (!confirm("Delete SSH host '" + selected.getAlias() + "' and save to config?")) return;
            hostData.remove(selected);
            try { cfgService.save(hostData); }
            catch (Exception ex) { error(ex); }
        });

        // Optional: keep Save button but not required
        configView.saveBtn.setOnAction(e -> {
            if (!confirm("Save all SSH config changes to ~/.ssh/config?")) return;
            try { cfgService.save(hostData); }
            catch (Exception ex) { error(ex); }
        });

        /* ===== SSH KEY TAB ===== */
        SshKeyService keyService = new SshKeyService();
        KeyManagerView keyView = new KeyManagerView();
        var keyData = FXCollections.observableArrayList(keyService.listKeys());
        keyView.table.setItems(keyData);

        Runnable refreshKeys = () -> {
            try {
                keyData.setAll(keyService.listKeys());
            } catch (Exception ex) {
                error(ex);
            }
        };

        keyView.createBtn.setOnAction(e -> {
            var d = keyView.createDialog();
            d.showAndWait().ifPresent(k -> {
                if (!confirm("Create SSH key '" + k.getName() + "'?")) return;
                try {
                    keyService.createKey(
                            k.getName(), k.getType(), "managed-by-javafx");
                    refreshKeys.run();
                } catch (Exception ex) { error(ex); }
            });
        });

        keyView.deleteBtn.setOnAction(e -> {
            var k = keyView.table.getSelectionModel().getSelectedItem();
            if (k == null) return;
            if (!confirm("Delete SSH key '" + k.getName() + "'? This cannot be undone.")) return;
            try {
                keyService.deleteKey(k);
                refreshKeys.run();
            } catch (Exception ex) { error(ex); }
        });

        keyView.copyBtn.setOnAction(e -> {
            var k = keyView.table.getSelectionModel().getSelectedItem();
            if (k == null || !k.isHasPublic()) return;
            if (!confirm("Copy public key for '" + k.getName() + "' to clipboard?")) return;
            try {
                var clip = new javafx.scene.input.ClipboardContent();
                clip.putString(keyService.readPublicKey(k));
                javafx.scene.input.Clipboard.getSystemClipboard().setContent(clip);
            } catch (Exception ex) { error(ex); }
        });

        /* ===== TABS ===== */
        TabPane tabs = new TabPane(
                new Tab("SSH Config", configView),
                new Tab("SSH Keys", keyView)
        );
        tabs.getTabs().forEach(t -> t.setClosable(false));

        stage.setTitle("SSH Config & Key Manager");
        stage.setScene(new Scene(tabs, 1000, 500));
        stage.show();
    }

    private boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        alert.setHeaderText(null);
        var res = alert.showAndWait();
        return res.isPresent() && res.get() == ButtonType.OK;
    }

    private void error(Exception ex) {
        new Alert(Alert.AlertType.ERROR, ex.getMessage()).show();
        ex.printStackTrace();
    }

    public static void main(String[] args) {
        launch();
    }
}