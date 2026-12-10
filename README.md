# مصروفي — MyExpenses

تطبيق أندرويد (Java) لتسجيل المصاريف الشخصية موزّعة على تصنيفات، باستخدام **Room Database** بجدولين بينهما علاقة **واحد إلى متعدد (1:N)**.

| | |
|---|---|
| **الاسم** | يحيى عبدالله زكريا الحوراني |
| **الرقم الجامعي** | 120213037 |
| **المساق** | DCSC 2305 — Assignment 1 (Room Database) |
| **المستودع** | `W2-MyExpenses-120213037` |

---

## لقطات الشاشة

### 1) شاشة التصنيفات — وفيها تصنيف متجاوز لميزانيته (الرقم بالأحمر)

<!-- ضع الصورة في مجلد screenshots بهذا الاسم (أو عدّل المسار) -->
<img src="screenshots/01-categories-over-budget.png" alt="شاشة التصنيفات" width="320">

### 2) جدول `expenses` من Database Inspector

<img src="screenshots/02-db-inspector-expenses.png" alt="جدول expenses في Database Inspector" width="800">

<!-- اختياري: احذف هذا القسم إذا لم تضف الصورة -->
### (اختياري) شاشة المصاريف لتصنيف واحد

<img src="screenshots/03-expenses-screen.png" alt="شاشة المصاريف" width="320">

---

## ما الذي يغطيه المشروع

| البند (حسب توزيع العلامات) | أين يوجد في الكود |
|---|---|
| الجدولان والمفتاح الأجنبي مع `CASCADE` | `data/Category.java`، `data/Expense.java` |
| الـ Dao والقاعدة (Singleton و IO) | `data/CategoryDao.java`، `data/ExpenseDao.java`، `data/ExpenseDatabase.java` |
| استعلام المجموع لكل تصنيف (`LEFT JOIN` و `GROUP BY`) | `CategoryDao.getCategoriesWithTotal()` + `data/CategoryTotal.java` |
| شاشة التصنيفات مع اللون الأحمر عند التجاوز | `MainActivity.java`، `CategoryAdapter.java` |
| شاشة المصاريف وتمرير رقم التصنيف عبر `Intent` | `ExpensesActivity.java`، `ExpenseAdapter.java` |
| الحذف بعد التأكيد، والتحديث التلقائي | `AlertDialog` في الشاشتين + `observe` على `LiveData` |
| **إضافي (+1):** مجموع كل المصاريف في شريط العنوان | `ExpenseDao.getGrandTotal()` + `MainActivity` |

## هيكل المشروع

```
app/src/main/java/com/example/myexpenses/
├── data/
│   ├── Category.java          ← جدول categories
│   ├── Expense.java           ← جدول expenses (FK + CASCADE + Index)
│   ├── CategoryTotal.java     ← نتيجة استعلام المجموع (ليس جدولاً)
│   ├── CategoryDao.java
│   ├── ExpenseDao.java
│   └── ExpenseDatabase.java   ← Singleton + خيط الكتابة في الخلفية
├── MainActivity.java          ← شاشة التصنيفات
├── ExpensesActivity.java      ← شاشة المصاريف
├── CategoryAdapter.java
├── ExpenseAdapter.java
└── AmountUtils.java           ← تنسيق المبالغ وقراءتها ومقارنة التجاوز

app/src/main/res/layout/
├── activity_main.xml   ├── item_category.xml
├── activity_expenses.xml └── item_expense.xml
```

## التشغيل

مكتبة Room مضافة في `app/build.gradle.kts`:

```kotlin
val roomVersion = "2.6.1"
implementation("androidx.room:room-runtime:$roomVersion")
annotationProcessor("androidx.room:room-compiler:$roomVersion")
```

افتح المشروع في Android Studio (**File ← Open**)، وانتظر انتهاء Gradle Sync، ثم شغّله بزر ▶ على محاكي أو جهاز (API 24 فأعلى).

الإعدادات: Java 11، `compileSdk 35`، `minSdk 24`، Android Gradle Plugin 8.7.3، Gradle 8.9.

---

## شرح أهم الأجزاء

### 1. الجداول والعلاقة 1:N
- `Category` هو **الطرف 1**: الحقول `id` (يتولد تلقائياً بـ `autoGenerate = true`)، و`name`، و`budget`.
- `Expense` هو **الطرف N**: فيه `categoryId`، واسم عموده في القاعدة `category_id` عبر `@ColumnInfo(name = "category_id")`.
- `@ForeignKey(entity = Category.class, parentColumns = "id", childColumns = "category_id", onDelete = ForeignKey.CASCADE)`:
  - أي مصروف يجب أن يشير إلى تصنيف موجود، وإلا ترفضه القاعدة (`FOREIGN KEY constraint failed`).
  - **CASCADE**: حذف تصنيف يجعل SQLite نفسها تحذف كل مصاريفه. لا نكتب كود حذف للمصاريف.
- `@Index("category_id")` يسرّع `WHERE category_id = ...`، ويحذّر Room إذا كان هناك مفتاح أجنبي بدون فهرس.
- `createdAt` يُعطى `System.currentTimeMillis()` لحظة الإضافة، ونرتب به من الأحدث إلى الأقدم.

### 2. استعلام المجموع لكل تصنيف
```sql
SELECT c.id AS id, c.name AS name, c.budget AS budget,
       COALESCE(SUM(e.amount), 0) AS total
FROM categories c
LEFT JOIN expenses e ON e.category_id = c.id
GROUP BY c.id, c.name, c.budget
```
- **`LEFT JOIN`** يُبقي التصنيف حتى لو لم يكن له مصاريف. أما `INNER JOIN` فكان سيُخفيه.
- **`GROUP BY`** يجمع كل صفوف مصاريف التصنيف في صف واحد حتى يحسب `SUM` لكل تصنيف على حدة.
- **`COALESCE(..., 0)`**: إذا لم يكن للتصنيف مصاريف يكون `SUM` = `NULL`، فنحوّله إلى `0`.
- النتيجة ليست جدولاً، لذلك `CategoryTotal` كلاس عادي **بدون `@Entity`**. Room يملؤه بمطابقة أسماء حقوله (`id, name, budget, total`) مع أسماء الأعمدة بعد `AS`.

### 3. الـ DAO و LiveData
- `@Insert` و`@Delete` يولّد Room كودهما. `@Delete` يحذف حسب المفتاح الأساسي.
- `getByCategory(int categoryId)` تستخدم المعامل `:categoryId` داخل الاستعلام، وترتب بـ `ORDER BY createdAt DESC`.
- دوال القراءة ترجع **`LiveData`**، فتنفّذ القراءة في الخلفية وحدها. وعند أي تغيير في الجداول المستخدمة في الاستعلام يعيد Room تنفيذه ويرسل النتيجة الجديدة.

### 4. قاعدة البيانات (Singleton + IO)
- `ExpenseDatabase.getInstance()` ينشئ نسخة **واحدة فقط** للتطبيق كله باسم الملف `expenses.db`:
  - `volatile`: حتى ترى كل الخيوط القيمة المحدّثة.
  - `synchronized` مع فحص مزدوج (Double-Checked Locking): حتى لا يُنشئ خيطان نسختين في نفس اللحظة.
  - `getApplicationContext()`: حتى لا نحتفظ بمرجع لـ Activity (تجنّب تسريب الذاكرة).
- `databaseWriteExecutor` (خيط واحد في الخلفية) تُنفَّذ عليه كل عمليات `insert` و`delete`، لأن Room يرمي استثناء إذا تم الوصول للقاعدة من الـ Main Thread (حتى لا تتجمد الواجهة).

### 5. الشاشات
- **MainActivity**: تتحقق من المدخلات، ثم تنفّذ `insert` في الخلفية. لا نحدّث القائمة يدوياً لأن `observe` يستقبل البيانات الجديدة.
- **اللون الأحمر**: في `CategoryAdapter.bind()` إذا `total > budget` يصبح لون الرقم أحمر، وإلا يرجع لونه الأصلي. نضبط الحالتين دائماً لأن RecyclerView **يعيد استخدام الصفوف**، فقد يبقى صف أحمر بالخطأ.
- **فتح المصاريف**: نرسل `categoryId` و`name` عبر `Intent.putExtra()`، وتستقبلهما `ExpensesActivity` بـ `getIntExtra()` و`getStringExtra()`. اسم التصنيف يظهر في شريط العنوان عبر `setTitle()`.
- **الحذف**: الضغط المطول يفتح `AlertDialog`. رسالة حذف التصنيف توضّح أن مصاريفه ستُحذف أيضاً، والحذف الفعلي يتم بعد زر «حذف» فقط وفي الخلفية.

### 6. التحديث التلقائي (لماذا يظهر المجموع الجديد بعد الرجوع؟)
استعلام المجاميع يقرأ من جدولي `categories` و`expenses`. عند إضافة مصروف في `ExpensesActivity` يتغير جدول `expenses`، فيعيد Room تنفيذ الاستعلام. `LiveData` **واعية بدورة الحياة**: وMainActivity في الخلفية لا تُرسل لها التحديثات، وعند الرجوع إليها تصلها **آخر قيمة فوراً** دون إعادة تحميل.

### 7. الميزة الإضافية (+1)
`ExpenseDao.getGrandTotal()` = `SELECT COALESCE(SUM(amount), 0) FROM expenses` ترجع `LiveData<Double>`. في `MainActivity` نراقبها ونضع النتيجة في شريط العنوان: `setTitle("Total: 240.5")`. تتحدث وحدها مع كل إضافة أو حذف، وحتى عند حذف تصنيف كامل (بسبب CASCADE).

---

## اختبار ما قبل التسليم
- [ ] أضفت تصنيفين، ولكل واحد ثلاثة مصاريف، وأحدهما يتجاوز ميزانيته.
- [ ] في شاشة التصنيفات: المجاميع صحيحة، والتصنيف المتجاوز رقمه بالأحمر.
- [ ] أغلقت التطبيق وفتحته: كل البيانات موجودة.
- [ ] حذفت أحد التصنيفين، وتأكدت من Database Inspector أن مصاريفه حُذفت من جدول `expenses`.
