package com.example.myexpenses;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myexpenses.data.Expense;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * يعرض مصاريف تصنيف واحد: الوصف، وقت الإضافة، والمبلغ.
 */
public class ExpenseAdapter extends ListAdapter<Expense, ExpenseAdapter.ExpenseViewHolder> {

    /** تنفّذه ExpensesActivity لتعرض نافذة تأكيد الحذف عند الضغط المطول. */
    public interface OnExpenseLongClickListener {
        void onExpenseLongClick(Expense expense);
    }

    private final OnExpenseLongClickListener listener;

    public ExpenseAdapter(OnExpenseLongClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ExpenseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_expense, parent, false);
        return new ExpenseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ExpenseViewHolder holder, int position) {
        Expense expense = getItem(position);
        holder.bind(expense);

        holder.itemView.setOnLongClickListener(v -> {
            listener.onExpenseLongClick(expense);
            return true;
        });
    }

    static class ExpenseViewHolder extends RecyclerView.ViewHolder {

        // تُستخدم على الـ Main Thread فقط (SimpleDateFormat ليس آمناً بين الخيوط)
        private static final SimpleDateFormat DATE_FORMAT =
                new SimpleDateFormat("yyyy/MM/dd  HH:mm", Locale.US);

        private final TextView titleText;
        private final TextView dateText;
        private final TextView amountText;

        ExpenseViewHolder(@NonNull View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.text_expense_title);
            dateText = itemView.findViewById(R.id.text_expense_date);
            amountText = itemView.findViewById(R.id.text_expense_amount);
        }

        void bind(Expense expense) {
            titleText.setText(expense.title);
            dateText.setText(DATE_FORMAT.format(new Date(expense.createdAt)));
            amountText.setText(AmountUtils.format(expense.amount));
        }
    }

    private static final DiffUtil.ItemCallback<Expense> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<Expense>() {
                @Override
                public boolean areItemsTheSame(@NonNull Expense oldItem, @NonNull Expense newItem) {
                    return oldItem.id == newItem.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull Expense oldItem, @NonNull Expense newItem) {
                    return oldItem.title.equals(newItem.title)
                            && Double.compare(oldItem.amount, newItem.amount) == 0
                            && oldItem.createdAt == newItem.createdAt;
                }
            };
}
