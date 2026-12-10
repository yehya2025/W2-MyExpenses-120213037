package com.example.myexpenses;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * أدوات صغيرة للمبالغ: التنسيق للعرض، وتحويل نص المستخدم إلى رقم، ومقارنة التجاوز.
 */
public final class AmountUtils {

    // "0.##": يعرض 100 بدل 100.0، و 85.5 كما هي، وبحد أقصى خانتين عشريتين.
    // Locale.US: حتى تظهر الأرقام 240.5 (وليس ٢٤٠٫٥) مهما كانت لغة الجهاز.
    private static final DecimalFormat FORMAT =
            new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US));

    private AmountUtils() {
        // كلاس أدوات: لا يُنشأ منه كائنات
    }

    public static String format(double value) {
        return FORMAT.format(value);
    }

    /**
     * يحوّل النص المُدخل إلى رقم، ويرجع null إذا كان فارغاً أو غير صالح.
     * يقبل الأرقام العربية (٠-٩) والفاصلة العشرية العربية، لأن بعض لوحات المفاتيح تكتبها.
     */
    public static Double parse(String text) {
        if (text == null) {
            return null;
        }
        StringBuilder normalized = new StringBuilder();
        for (char ch : text.trim().toCharArray()) {
            if (ch >= '٠' && ch <= '٩') {          // ٠ - ٩
                normalized.append((char) ('0' + (ch - '٠')));
            } else if (ch >= '۰' && ch <= '۹') {   // ۰ - ۹ (الفارسية)
                normalized.append((char) ('0' + (ch - '۰')));
            } else if (ch == '٫' || ch == ',') {        // ٫ أو , كفاصلة عشرية
                normalized.append('.');
            } else {
                normalized.append(ch);
            }
        }
        if (normalized.length() == 0) {
            return null;
        }
        try {
            double value = Double.parseDouble(normalized.toString());
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                return null;
            }
            return value;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * هل تجاوز المجموع الميزانية؟ نقارن بالقروش (× 100) حتى لا تخدعنا كسور double،
     * مثلاً 0.1 + 0.2 = 0.30000000000000004 يجب ألا يُعتبر تجاوزاً لميزانية 0.3.
     */
    public static boolean isOverBudget(double total, double budget) {
        return Math.round(total * 100) > Math.round(budget * 100);
    }
}
