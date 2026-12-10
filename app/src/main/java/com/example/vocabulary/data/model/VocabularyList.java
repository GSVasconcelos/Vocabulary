package com.example.vocabulary.data.model;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "vocabulary_lists")
public class VocabularyList {

    public static final int TYPE_STANDARD = 0;
    public static final int TYPE_SIMPLE = 1;
    public static final int TYPE_DICTIONARY = 2;

    @PrimaryKey(autoGenerate = true)
    private long id;

    private String name;
    private String description;
    private long createdAt;
    private int listType;

    public VocabularyList(String name, String description, long createdAt, int listType) {
        this.name = name;
        this.description = description;
        this.createdAt = createdAt;
        this.listType = listType;
    }

    @Ignore
    public VocabularyList(String name, String description, long createdAt) {
        this(name, description, createdAt, TYPE_STANDARD);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public int getListType() {
        return listType;
    }

    public void setListType(int listType) {
        this.listType = listType;
    }
}
