package com.example.vocabulary.data.model;

import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.ArrayList;
import java.util.List;

@Entity(
    tableName = "vocabulary_items",
    foreignKeys = @ForeignKey(
        entity = VocabularyList.class,
        parentColumns = "id",
        childColumns = "listId",
        onDelete = ForeignKey.CASCADE
    ),
    indices = {@Index(value = "listId")}
)
public class VocabularyItem {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private long listId;
    private String primaryText;
    private String associationText;

    @Nullable
    private String associationText2;

    @Nullable
    private String associationText3;

    private int reviewCount;
    private int correctCount;

    public VocabularyItem(
            long listId,
            String primaryText,
            String associationText,
            @Nullable String associationText2,
            @Nullable String associationText3,
            int reviewCount,
            int correctCount
    ) {
        this.listId = listId;
        this.primaryText = primaryText;
        this.associationText = associationText;
        this.associationText2 = associationText2;
        this.associationText3 = associationText3;
        this.reviewCount = reviewCount;
        this.correctCount = correctCount;
    }

    @Ignore
    public VocabularyItem(long listId, String primaryText, String associationText, int reviewCount, int correctCount) {
        this(listId, primaryText, associationText, null, null, reviewCount, correctCount);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getListId() {
        return listId;
    }

    public void setListId(long listId) {
        this.listId = listId;
    }

    public String getPrimaryText() {
        return primaryText;
    }

    public void setPrimaryText(String primaryText) {
        this.primaryText = primaryText;
    }

    public String getAssociationText() {
        return associationText;
    }

    public void setAssociationText(String associationText) {
        this.associationText = associationText;
    }

    @Nullable
    public String getAssociationText2() {
        return associationText2;
    }

    public void setAssociationText2(@Nullable String associationText2) {
        this.associationText2 = associationText2;
    }

    @Nullable
    public String getAssociationText3() {
        return associationText3;
    }

    public void setAssociationText3(@Nullable String associationText3) {
        this.associationText3 = associationText3;
    }

    public int getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(int reviewCount) {
        this.reviewCount = reviewCount;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public void setCorrectCount(int correctCount) {
        this.correctCount = correctCount;
    }

    /**
     * Retorna todas as associações preenchidas (de 1 até 3).
     */
    public List<String> buildAssociationsList() {
        List<String> list = new ArrayList<>();
        addIfNotBlank(list, associationText);
        addIfNotBlank(list, associationText2);
        addIfNotBlank(list, associationText3);
        return list;
    }

    public String formatAssociations(String separator) {
        List<String> list = buildAssociationsList();
        return String.join(separator, list);
    }

    private void addIfNotBlank(List<String> target, @Nullable String value) {
        if (value != null && !value.trim().isEmpty()) {
            target.add(value.trim());
        }
    }
}
