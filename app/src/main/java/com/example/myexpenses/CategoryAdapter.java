package com.example.myexpenses;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myexpenses.data.CategoryTotal;

import java.util.Objects;

/**
 * يعرض قائمة التصنيفات: الاسم + "المجموع / الميزانية"، والرقم بالأحمر عند التجاوز.
 * ListAdapter + DiffUtil: عند وصول قائمة جديدة من LiveData يحدّث فقط الصفوف التي تغيّرت.
 */
public class CategoryAdapter extends ListAdapter<CategoryTotal, CategoryAdapter.CategoryViewHolder> {

    /** تنفّذه MainActivity لتعرف متى ضُغط على تصنيف (فتح مصاريفه) أو ضُغط مطولاً (حذفه). */
    public interface OnCategoryClickListener {
        void onCategoryClick(CategoryTotal category);

        void onCategoryLongClick(CategoryTotal category);
    }

    private final OnCategoryClickListener listener;

    public CategoryAdapter(OnCategoryClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        CategoryTotal category = getItem(position);
        holder.bind(category);

        holder.itemView.setOnClickListener(v -> listener.onCategoryClick(category));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onCategoryLongClick(category);
            return true; // true = استهلكنا الضغط المطول، فلا يُعامل كضغطة عادية أيضاً
        });
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {

        private final TextView nameText;
        private final TextView amountsText;
        // نحفظ اللون الأصلي حتى نرجع إليه: الصفوف يُعاد استخدامها (Recycling)
        private final ColorStateList defaultAmountsColor;

        CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            nameText = itemView.findViewById(R.id.text_category_name);
            amountsText = itemView.findViewById(R.id.text_category_amounts);
            defaultAmountsColor = amountsText.getTextColors();
        }

        void bind(CategoryTotal category) {
            Context context = itemView.getContext();
            nameText.setText(category.name);

            // مثال: "100 / 85" = المجموع / الميزانية
            amountsText.setText(context.getString(R.string.category_amounts,
                    AmountUtils.format(category.total),
                    AmountUtils.format(category.budget)));

            // نضبط اللون في الحالتين دائماً، وإلا قد يبقى صف معاد استخدامه أحمر بالخطأ
            if (AmountUtils.isOverBudget(category.total, category.budget)) {
                amountsText.setTextColor(ContextCompat.getColor(context, R.color.over_budget));
            } else {
                amountsText.setTextColor(defaultAmountsColor);
            }
        }
    }

    private static final DiffUtil.ItemCallback<CategoryTotal> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<CategoryTotal>() {
                @Override
                public boolean areItemsTheSame(@NonNull CategoryTotal oldItem,
                                               @NonNull CategoryTotal newItem) {
                    return oldItem.id == newItem.id; // نفس التصنيف؟
                }

                @Override
                public boolean areContentsTheSame(@NonNull CategoryTotal oldItem,
                                                  @NonNull CategoryTotal newItem) {
                    return Objects.equals(oldItem.name, newItem.name)  // نفس المحتوى المعروض؟
                            && Double.compare(oldItem.budget, newItem.budget) == 0
                            && Double.compare(oldItem.total, newItem.total) == 0;
                }
            };
}
