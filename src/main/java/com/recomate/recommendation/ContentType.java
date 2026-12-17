package com.recomate.recommendation;

public enum ContentType {
    MOVIE("movie"), TV("tv");

    private final String value;
    ContentType(String value) { this.value = value; }
    public String value() { return value; }

    /** "movie" | "tv"가 아니면 null */
    public static ContentType fromValue(String value) {
        for (ContentType type : values()) {
            if (type.value.equals(value)) return type;
        }
        return null;
    }
}