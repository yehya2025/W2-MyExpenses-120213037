package com.example.myexpenses.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * قاعدة البيانات: تضم الجدولين، بنسخة واحدة فقط (Singleton)، واسم الملف expenses.db
 */
@Database(entities = {Category.class, Expense.class}, version = 1, exportSchema = false)
public abstract class ExpenseDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "expenses.db";

    // volatile: أي خيط يرى القيمة المحدّثة فوراً بعد إنشاء النسخة
    private static volatile ExpenseDatabase instance;

    /*
     * خيط IO للكتابة في الخلفية.
     * Room يمنع الاستعلامات على الـ Main Thread (حتى لا تتجمد الواجهة)،
     * لذلك ننفذ insert و delete هنا. خيط واحد يضمن تنفيذ عمليات الكتابة بالترتيب.
     * (القراءة لا تحتاجه: LiveData تنفذ الاستعلام في الخلفية تلقائياً.)
     */
    public static final ExecutorService databaseWriteExecutor =
            Executors.newSingleThreadExecutor();

    // Room يولّد تنفيذ هاتين الدالتين أثناء البناء
    public abstract CategoryDao categoryDao();

    public abstract ExpenseDao expenseDao();

    public static ExpenseDatabase getInstance(Context context) {
        if (instance == null) {                         // فحص أول سريع بدون قفل
            synchronized (ExpenseDatabase.class) {      // خيط واحد فقط يدخل هنا في نفس اللحظة
                if (instance == null) {                 // فحص ثانٍ: ربما أنشأها خيط آخر قبلنا
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(), // لتجنب تسريب الـ Activity
                                    ExpenseDatabase.class,
                                    DATABASE_NAME)
                            .build();
                }
            }
        }
        return instance;
    }
}
