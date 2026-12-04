package com.konprostart.mininotes;

/** A single note. Immutable value object. */
public final class Note {

    private final long id;
    private final String title;
    private final String body;
    private final long createdAt;

    public Note(long id, String title, String body, long createdAt) {
        this.id = id;
        this.title = title == null ? "" : title;
        this.body = body == null ? "" : body;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public boolean hasTitle() {
        return !title.trim().isEmpty();
    }

    public boolean hasBody() {
        return !body.trim().isEmpty();
    }
}
