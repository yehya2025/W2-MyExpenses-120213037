package com.example.myexpenses.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ExpenseDao {

    @Insert
    void insert(Expense expense);

    @Delete
    void delete(Expense expense);

    // مصاريف تصنيف واحد فقط، من الأحدث إلى الأقدم.
    // id DESC يحسم الترتيب إذا أُضيف مصروفان في نفس الميلي ثانية.
    @Query("SELECT * FROM expenses "
            + "WHERE category_id = :categoryId "
            + "ORDER BY createdAt DESC, id DESC")
    LiveData<List<Expense>> getByCategory(int categoryId);

    // الميزة الإضافية (+1): مجموع كل المصاريف لعرضه في شريط عنوان شاشة التصنيفات
    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses")
    LiveData<Double> getGrandTotal();
}
