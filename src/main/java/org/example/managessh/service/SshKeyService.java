package org.example.managessh.service;

import org.example.managessh.model.SshKey;

import java.nio.file.*;
import java.util.*;

public class SshKeyService {

    private final Path sshDir =
            Path.of(System.getProperty("user.home"), ".ssh");

    /* ===== LIST ===== */
    public List<SshKey> listKeys() throws Exception {
        if (!Files.exists(sshDir)) return new ArrayList<>();

        List<SshKey> keys = new ArrayList<>();
        // Exclude common non-key files in ~/.ssh
        Set<String> exclude = Set.of("known_hosts", "config", "authorized_keys", "authorized_keys2", "ssh_config");

        try (var stream = Files.list(sshDir)) {
            stream
                    .filter(p -> Files.isRegularFile(p))
                    .filter(p -> !p.getFileName().toString().endsWith(".pub"))
                    .filter(p -> !exclude.contains(p.getFileName().toString()))
                    .forEach(p -> {
                        String name = p.getFileName().toString();
                        Path pub = p.resolveSibling(name + ".pub");

                        SshKey k = new SshKey();
                        k.setName(name);
                        k.setPrivatePath(p.toString());
                        k.setPublicPath(pub.toString());
                        k.setHasPublic(Files.exists(pub));
                        // best-effort type inference
                        String lower = name.toLowerCase(Locale.ROOT);
                        k.setType(lower.contains("ed25519") ? "ed25519" : (lower.contains("rsa") ? "rsa" : "unknown"));

                        keys.add(k);
                    });
        }
        return keys;
    }

    /* ===== CREATE ===== */
    public void createKey(String name, String type, String comment)
            throws Exception {

        Files.createDirectories(sshDir);
        Path keyPath = sshDir.resolve(name);

        List<String> cmd = List.of(
                "ssh-keygen",
                "-t", type,
                "-f", keyPath.toString(),
                "-C", comment,
                "-N", ""
        );

        Process p = new ProcessBuilder(cmd)
                .inheritIO()
                .start();

        if (p.waitFor() != 0)
            throw new RuntimeException("ssh-keygen failed");
    }

    /* ===== DELETE ===== */
    public void deleteKey(SshKey k) throws Exception {
        Files.deleteIfExists(Path.of(k.getPrivatePath()));
        Files.deleteIfExists(Path.of(k.getPublicPath()));
    }

    /* ===== RENAME ===== */
    public void renameKey(SshKey k, String newName) throws Exception {
        Path oldPriv = Path.of(k.getPrivatePath());
        Path oldPub = Path.of(k.getPublicPath());

        Path newPriv = oldPriv.resolveSibling(newName);
        Path newPub = oldPub.resolveSibling(newName + ".pub");

        Files.move(oldPriv, newPriv);
        if (Files.exists(oldPub))
            Files.move(oldPub, newPub);
    }

    /* ===== READ PUBLIC KEY ===== */
    public String readPublicKey(SshKey k) throws Exception {
        return Files.readString(Path.of(k.getPublicPath()));
    }
}