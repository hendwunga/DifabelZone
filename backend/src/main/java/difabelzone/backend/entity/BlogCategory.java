package difabelzone.backend.entity;

public enum BlogCategory {
    BATIK("Batik"),
    PEMBERDAYAAN("Pemberdayaan Difabel"),
    BERITA("Berita"),
    EVENT("Event");

    private final String displayName;

    BlogCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
