package com.example.myexpenses.data;

/**
 * نتيجة استعلام getCategoriesWithTotal() — ليست جدولاً، لذلك لا يوجد @Entity.
 *
 * Room يملأ هذا الكلاس تلقائياً بمطابقة اسم كل حقل مع اسم العمود في SELECT:
 *   c.id AS id, c.name AS name, c.budget AS budget, ... AS total
 */
public class CategoryTotal {

    public int id;

    public String name;

    public double budget;

    // مجموع مصاريف التصنيف (0 إذا لم يكن له مصاريف بفضل COALESCE)
    public double total;
}
