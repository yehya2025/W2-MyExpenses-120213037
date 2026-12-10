package com.example.myexpenses.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface CategoryDao {

    @Insert
    void insert(Category category);

    // @Delete يحذف الصف الذي له نفس المفتاح الأساسي (id) للكائن المُمرَّر
    @Delete
    void delete(Category category);

    // حذف مباشر بالرقم: نستخدمه من الشاشة لأن القائمة تعرض CategoryTotal وليس Category
    @Query("DELETE FROM categories WHERE id = :categoryId")
    void deleteById(int categoryId);

    /*
     * لكل تصنيف: الاسم والميزانية ومجموع مصاريفه.
     * - LEFT JOIN: يُبقي التصنيف حتى لو لم يكن له أي مصروف.
     * - GROUP BY: يجمع كل مصاريف التصنيف في صف واحد.
     * - COALESCE(SUM(e.amount), 0): مجموع تصنيف بلا مصاريف يكون NULL، فنحوّله إلى 0.
     * لأن الاستعلام يقرأ من جدولين، يعيد Room تنفيذه تلقائياً عند أي تغيير في
     * categories أو expenses، فتتحدث القائمة وحدها عبر LiveData.
     */
    @Query("SELECT c.id AS id, c.name AS name, c.budget AS budget, "
            + "COALESCE(SUM(e.amount), 0) AS total "
            + "FROM categories c "
            + "LEFT JOIN expenses e ON e.category_id = c.id "
            + "GROUP BY c.id, c.name, c.budget "
            + "ORDER BY c.id")
    LiveData<List<CategoryTotal>> getCategoriesWithTotal();
}
