package org.example.managessh.service;

import org.example.managessh.model.SshHost;

import java.nio.file.*;
import java.util.*;

public class SshConfigService {

    private final Path configPath;

    public SshConfigService(Path configPath) {
        this.configPath = configPath;
    }

    public List<SshHost> load() throws Exception {
        if (!Files.exists(configPath)) return new ArrayList<>();

        List<SshHost> result = new ArrayList<>();
        SshHost current = null;

        for (String raw : Files.readAllLines(configPath)) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;

            if (line.startsWith("Host ")) {
                current = new SshHost();
                current.setAlias(line.substring(5).trim());
                result.add(current);
                continue;
            }

            if (current == null) continue;

            String[] parts = line.split("\\s+", 2);
            if (parts.length < 2) continue;

            switch (parts[0]) {
                case "HostName" -> current.setHostName(parts[1]);
                case "User" -> current.setUser(parts[1]);
                case "Port" -> current.setPort(Integer.parseInt(parts[1]));
                case "IdentityFile" -> current.setIdentityFile(parts[1]);
            }
        }
        return result;
    }

    public void save(List<SshHost> hosts) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (SshHost h : hosts) {
            sb.append("Host ").append(h.getAlias()).append("\n")
                    .append("  HostName ").append(h.getHostName()).append("\n")
                    .append("  User ").append(h.getUser()).append("\n")
                    .append("  Port ").append(h.getPort()).append("\n")
                    .append("  IdentityFile ").append(h.getIdentityFile()).append("\n\n");
        }

        Files.createDirectories(configPath.getParent());
        Files.writeString(
                configPath,
                sb.toString(),
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        );
    }
}