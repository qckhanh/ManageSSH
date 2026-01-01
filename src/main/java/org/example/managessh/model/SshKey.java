package org.example.managessh.model;


public class SshKey {
    private String name;        // id_ed25519_home
    private String privatePath;
    private String publicPath;
    private String type;        // ed25519 / rsa
    private boolean hasPublic;

    // getters / setters

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPrivatePath() {
        return privatePath;
    }

    public void setPrivatePath(String privatePath) {
        this.privatePath = privatePath;
    }

    public String getPublicPath() {
        return publicPath;
    }

    public void setPublicPath(String publicPath) {
        this.publicPath = publicPath;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public boolean isHasPublic() {
        return hasPublic;
    }

    public void setHasPublic(boolean hasPublic) {
        this.hasPublic = hasPublic;
    }
}
