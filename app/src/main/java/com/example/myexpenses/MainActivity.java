package com.example.myexpenses;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myexpenses.data.Category;
import com.example.myexpenses.data.CategoryDao;
import com.example.myexpenses.data.CategoryTotal;
import com.example.myexpenses.data.ExpenseDao;
import com.example.myexpenses.data.ExpenseDatabase;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * شاشة التصنيفات: إضافة تصنيف، عرض المجموع / الميزانية لكل تصنيف،
 * فتح مصاريف التصنيف بالضغط، وحذفه بالضغط المطول بعد التأكيد.
 * شريط العنوان يعرض مجموع كل المصاريف (الميزة الإضافية +1).
 */
public class MainActivity extends AppCompatActivity implements CategoryAdapter.OnCategoryClickListener {

    private TextInputLayout nameLayout;
    private TextInputLayout budgetLayout;
    private TextInputEditText nameInput;
    private TextInputEditText budgetInput;
    private TextView emptyText;

    private CategoryDao categoryDao;
    private ExpenseDao expenseDao;
    private CategoryAdapter categoryAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        applySystemBarInsets();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        nameLayout = findViewById(R.id.layout_category_name);
        budgetLayout = findViewById(R.id.layout_category_budget);
        nameInput = findViewById(R.id.input_category_name);
        budgetInput = findViewById(R.id.input_category_budget);
        emptyText = findViewById(R.id.text_empty_categories);

        // نفس النسخة الوحيدة من قاعدة البيانات في كل التطبيق (Singleton)
        ExpenseDatabase database = ExpenseDatabase.getInstance(this);
        categoryDao = database.categoryDao();
        expenseDao = database.expenseDao();

        categoryAdapter = new CategoryAdapter(this);
        RecyclerView recyclerView = findViewById(R.id.recycler_categories);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(categoryAdapter);

        findViewById(R.id.button_add_category).setOnClickListener(v -> addCategory());

        // التحديث التلقائي: كلما تغيّر جدول categories أو expenses يعيد Room الاستعلام
        // ويصل الناتج هنا. وعند الرجوع من شاشة المصاريف تصل آخر قيمة فوراً بدون إعادة تحميل.
        categoryDao.getCategoriesWithTotal().observe(this, categories -> {
            categoryAdapter.submitList(categories);
            emptyText.setVisibility(categories.isEmpty() ? View.VISIBLE : View.GONE);
        });

        // الميزة الإضافية (+1): "Total: 240.5" في شريط العنوان، يتحدث وحده
        expenseDao.getGrandTotal().observe(this, grandTotal -> {
            double value = (grandTotal == null) ? 0 : grandTotal;
            setTitle(getString(R.string.title_total, AmountUtils.format(value)));
        });
    }

    private void addCategory() {
        nameLayout.setError(null);
        budgetLayout.setError(null);

        String name = textOf(nameInput);
        Double budget = AmountUtils.parse(textOf(budgetInput));

        if (name.isEmpty()) {
            nameLayout.setError(getString(R.string.error_name_required));
            return;
        }
        if (budget == null || budget <= 0) {
            budgetLayout.setError(getString(R.string.error_budget_invalid));
            return;
        }

        Category category = new Category(name, budget);
        // الكتابة في خيط الخلفية (IO)، وليس على الـ Main Thread
        ExpenseDatabase.databaseWriteExecutor.execute(() -> categoryDao.insert(category));

        // لا نحدّث القائمة يدوياً: LiveData ستصلها البيانات الجديدة تلقائياً
        nameInput.setText("");
        budgetInput.setText("");
        nameInput.requestFocus();
    }

    /** الضغط على تصنيف: نفتح شاشة مصاريفه ونرسل رقمه واسمه عبر Intent. */
    @Override
    public void onCategoryClick(CategoryTotal category) {
        Intent intent = new Intent(this, ExpensesActivity.class);
        intent.putExtra(ExpensesActivity.EXTRA_CATEGORY_ID, category.id);
        intent.putExtra(ExpensesActivity.EXTRA_CATEGORY_NAME, category.name);
        startActivity(intent);
    }

    /** الضغط المطول: نافذة تأكيد توضّح أن مصاريف التصنيف ستُحذف أيضاً (CASCADE). */
    @Override
    public void onCategoryLongClick(CategoryTotal category) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_category_title)
                .setMessage(getString(R.string.dialog_delete_category_message, category.name))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) ->
                        ExpenseDatabase.databaseWriteExecutor.execute(() ->
                                categoryDao.deleteById(category.id)))
                .show();
    }

    private static String textOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    /** يمنع تداخل المحتوى مع شريط الحالة وشريط التنقل ولوحة المفاتيح (Edge-to-Edge). */
    private void applySystemBarInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
                            | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }
}
