package com.example.myexpenses.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * جدول التصنيفات (categories).
 * كل صف = تصنيف واحد (مواصلات، طعام، كتب...) وله ميزانية شهرية.
 * هذا هو الطرف "1" في علاقة 1:N (تصنيف واحد له مصاريف كثيرة).
 */
@Entity(tableName = "categories")
public class Category {

    // مفتاح أساسي يولّده Room تلقائياً: 1، 2، 3 ...
    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull
    public String name;

    public double budget;

    // لا نمرر id هنا: عند الإضافة يبقى 0 فيولّد Room قيمته تلقائياً
    public Category(@NonNull String name, double budget) {
        this.name = name;
        this.budget = budget;
    }
}
