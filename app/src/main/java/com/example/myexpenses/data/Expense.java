package com.example.myexpenses.data;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * جدول المصاريف (expenses) — الطرف "N" في العلاقة.
 *
 * المفتاح الأجنبي: العمود category_id يشير إلى categories.id
 * onDelete = CASCADE: عند حذف تصنيف تحذف قاعدة البيانات كل مصاريفه تلقائياً.
 * Index على category_id: يسرّع البحث عن مصاريف تصنيف معيّن (ويطلبه Room مع أي FK).
 */
@Entity(
        tableName = "expenses",
        foreignKeys = @ForeignKey(
                entity = Category.class,
                parentColumns = "id",
                childColumns = "category_id",
                onDelete = ForeignKey.CASCADE),
        indices = @Index("category_id"))
public class Expense {

    @PrimaryKey(autoGenerate = true)
    public int id;

    // الحقل في Java اسمه categoryId، لكن العمود في قاعدة البيانات اسمه category_id
    @ColumnInfo(name = "category_id")
    public int categoryId;

    @NonNull
    public String title;

    public double amount;

    // وقت الإضافة بالميلي ثانية = System.currentTimeMillis()
    public long createdAt;

    public Expense(int categoryId, @NonNull String title, double amount, long createdAt) {
        this.categoryId = categoryId;
        this.title = title;
        this.amount = amount;
        this.createdAt = createdAt;
    }
}
