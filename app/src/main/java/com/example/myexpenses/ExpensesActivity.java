package com.example.myexpenses;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myexpenses.data.Expense;
import com.example.myexpenses.data.ExpenseDao;
import com.example.myexpenses.data.ExpenseDatabase;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * شاشة المصاريف: تعرض مصاريف تصنيف واحد فقط (يصل رقمه واسمه عبر Intent)،
 * وتسمح بإضافة مصروف، وحذفه بالضغط المطول بعد التأكيد.
 */
public class ExpensesActivity extends AppCompatActivity implements ExpenseAdapter.OnExpenseLongClickListener {

    // مفاتيح الـ Intent: ثوابت عامة حتى تستخدمها MainActivity بنفس الاسم بدون أخطاء كتابة
    public static final String EXTRA_CATEGORY_ID = "com.example.myexpenses.EXTRA_CATEGORY_ID";
    public static final String EXTRA_CATEGORY_NAME = "com.example.myexpenses.EXTRA_CATEGORY_NAME";

    private int categoryId;

    private TextInputLayout titleLayout;
    private TextInputLayout amountLayout;
    private TextInputEditText titleInput;
    private TextInputEditText amountInput;
    private TextView emptyText;
    private RecyclerView recyclerView;

    private ExpenseDao expenseDao;
    private ExpenseAdapter expenseAdapter;

    // بعد الإضافة نصعد لأعلى القائمة حتى يظهر المصروف الجديد (الأحدث في الأعلى)
    private boolean scrollToTopOnNextUpdate = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // استلام رقم التصنيف واسمه من الـ Intent
        categoryId = getIntent().getIntExtra(EXTRA_CATEGORY_ID, -1);
        String categoryName = getIntent().getStringExtra(EXTRA_CATEGORY_NAME);
        if (categoryId == -1) {
            // لا يوجد تصنيف صالح: المصروف لا يُحفظ برقم تصنيف غير موجود (المفتاح الأجنبي)
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_expenses);
        applySystemBarInsets();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true); // سهم الرجوع
        }
        // اسم التصنيف في شريط العنوان
        setTitle(categoryName != null ? categoryName : getString(R.string.app_name));

        titleLayout = findViewById(R.id.layout_expense_title);
        amountLayout = findViewById(R.id.layout_expense_amount);
        titleInput = findViewById(R.id.input_expense_title);
        amountInput = findViewById(R.id.input_expense_amount);
        emptyText = findViewById(R.id.text_empty_expenses);

        expenseDao = ExpenseDatabase.getInstance(this).expenseDao();

        expenseAdapter = new ExpenseAdapter(this);
        recyclerView = findViewById(R.id.recycler_expenses);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(expenseAdapter);

        findViewById(R.id.button_add_expense).setOnClickListener(v -> addExpense());

        // مصاريف هذا التصنيف فقط، من الأحدث إلى الأقدم، وتتحدث وحدها عند الإضافة/الحذف
        expenseDao.getByCategory(categoryId).observe(this, expenses -> {
            expenseAdapter.submitList(expenses, () -> {
                if (scrollToTopOnNextUpdate) {
                    recyclerView.scrollToPosition(0);
                    scrollToTopOnNextUpdate = false;
                }
            });
            emptyText.setVisibility(expenses.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void addExpense() {
        titleLayout.setError(null);
        amountLayout.setError(null);

        String title = textOf(titleInput);
        Double amount = AmountUtils.parse(textOf(amountInput));

        if (title.isEmpty()) {
            titleLayout.setError(getString(R.string.error_title_required));
            return;
        }
        if (amount == null || amount <= 0) {
            amountLayout.setError(getString(R.string.error_amount_invalid));
            return;
        }

        Expense expense = new Expense(categoryId, title, amount, System.currentTimeMillis());
        scrollToTopOnNextUpdate = true;
        ExpenseDatabase.databaseWriteExecutor.execute(() -> expenseDao.insert(expense));

        titleInput.setText("");
        amountInput.setText("");
        titleInput.requestFocus();
    }

    /** الضغط المطول على مصروف: تأكيد ثم حذف في الخلفية. */
    @Override
    public void onExpenseLongClick(Expense expense) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dialog_delete_expense_title)
                .setMessage(getString(R.string.dialog_delete_expense_message,
                        expense.title, AmountUtils.format(expense.amount)))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) ->
                        ExpenseDatabase.databaseWriteExecutor.execute(() ->
                                expenseDao.delete(expense)))
                .show();
    }

    /** سهم الرجوع في شريط العنوان يعمل مثل زر الرجوع. */
    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private static String textOf(TextInputEditText input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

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
