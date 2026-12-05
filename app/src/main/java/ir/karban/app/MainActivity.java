package ir.karban.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_CREATE_BACKUP = 4101;
    private static final int REQ_OPEN_BACKUP = 4102;
    private static final int REQ_NOTIFICATIONS = 4103;

    private static final int NAVY = Color.rgb(21, 59, 89);
    private static final int BLUE = Color.rgb(40, 116, 154);
    private static final int BG = Color.rgb(243, 246, 250);
    private static final int TEXT = Color.rgb(34, 48, 61);
    private static final int MUTED = Color.rgb(111, 127, 141);
    private static final int BORDER = Color.rgb(226, 233, 239);

    private TaskDb db;
    private LinearLayout taskContainer;
    private TextView countAll, countToday, countDone;
    private EditText searchBox;
    private String activeFilter = "همه";
    private String searchText = "";
    private List<TaskItem> allTasks = new ArrayList<>();

    @Override protected void attachBaseContext(Context newBase) {
        Locale locale = new Locale("fa", "IR");
        Locale.setDefault(locale);
        Configuration config = new Configuration(newBase.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);
        super.attachBaseContext(newBase.createConfigurationContext(config));
    }

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(NAVY);
        getWindow().setNavigationBarColor(BG);
        if (Build.VERSION.SDK_INT >= 29) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        db = new TaskDb(this);
        createNotificationChannel();
        requestNotificationPermissionIfNeeded();
        buildScreen();
    }

    @Override protected void onDestroy() {
        if (db != null) db.close();
        super.onDestroy();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(BG);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(14));
        content.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        content.addView(buildHeader());
        content.addView(buildStats(), lpMatch(dp(14)));
        content.addView(buildTaskHeading(), lpMatch(dp(20)));
        content.addView(buildFilters(), lpMatch(dp(10)));
        searchBox = new EditText(this);
        searchBox.setSingleLine(true);
        searchBox.setTextSize(14);
        searchBox.setTextColor(TEXT);
        searchBox.setHintTextColor(MUTED);
        searchBox.setHint("جست‌وجو در عنوان و توضیحات کارها");
        searchBox.setPadding(dp(14), dp(8), dp(14), dp(8));
        searchBox.setCompoundDrawablePadding(dp(8));
        searchBox.setBackground(roundRect(Color.WHITE, BORDER, 14));
        content.addView(searchBox, lpMatch(dp(12)));
        searchBox.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchText = s.toString().trim();
                renderTasks();
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        taskContainer = new LinearLayout(this);
        taskContainer.setOrientation(LinearLayout.VERTICAL);
        taskContainer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        content.addView(taskContainer, lpMatch(dp(8)));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setPadding(dp(16), dp(10), dp(16), dp(12));
        bottom.setGravity(Gravity.CENTER);
        bottom.setBackgroundColor(Color.WHITE);
        Button add = button("＋  ثبت کار جدید", BLUE, Color.WHITE);
        add.setTextSize(16);
        add.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        bottom.addView(add, new LinearLayout.LayoutParams(-1, dp(52)));
        add.setOnClickListener(v -> showTaskDialog(null));
        root.addView(bottom);

        setContentView(root);
        refreshData();
    }

    private View buildHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(18), dp(18), dp(18), dp(18));
        header.setBackground(roundRect(NAVY, NAVY, 22));
        header.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        TextView name = text("کاربان", 24, Color.WHITE, true);
        TextView tagline = text("مدیریت ساده و منظم کارهای شما", 12, Color.rgb(211, 228, 239), false);
        brand.addView(name);
        brand.addView(tagline);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1f));
        Button backup = button("پشتیبان", Color.rgb(43, 83, 113), Color.WHITE);
        backup.setTextSize(12);
        top.addView(backup, new LinearLayout.LayoutParams(dp(88), dp(38)));
        backup.setOnClickListener(v -> showBackupMenu());
        header.addView(top);

        TextView greeting = text("امروز را با برنامه‌ریزی شروع کنید", 16, Color.WHITE, true);
        greeting.setPadding(0, dp(22), 0, dp(4));
        header.addView(greeting);
        TextView date = text(todayJalaliLabel(), 13, Color.rgb(211, 228, 239), false);
        header.addView(date);
        return header;
    }

    private View buildStats() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        countAll = new TextView(this);
        countToday = new TextView(this);
        countDone = new TextView(this);
        row.addView(statCard("کل کارها", countAll, BLUE), new LinearLayout.LayoutParams(0, dp(88), 1f));
        View gap1 = new View(this);
        row.addView(gap1, new LinearLayout.LayoutParams(dp(8), 1));
        row.addView(statCard("امروز", countToday, Color.rgb(36, 143, 119)), new LinearLayout.LayoutParams(0, dp(88), 1f));
        View gap2 = new View(this);
        row.addView(gap2, new LinearLayout.LayoutParams(dp(8), 1));
        row.addView(statCard("انجام‌شده", countDone, Color.rgb(112, 124, 139)), new LinearLayout.LayoutParams(0, dp(88), 1f));
        return row;
    }

    private View statCard(String label, TextView number, int accent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackground(roundRect(Color.WHITE, BORDER, 16));
        number.setTextSize(22);
        number.setTextColor(accent);
        number.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        TextView l = text(label, 11, MUTED, false);
        card.addView(number);
        card.addView(l);
        return card;
    }

    private View buildTaskHeading() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView title = text("فهرست کارها", 18, TEXT, true);
        row.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView hint = text("برای ویرایش روی هر کار بزنید", 11, MUTED, false);
        row.addView(hint);
        return row;
    }

    private View buildFilters() {
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        String[] filters = {"همه", "امروز", "عقب‌افتاده", "انجام‌شده"};
        for (String f : filters) {
            TextView chip = text(f, 12, f.equals(activeFilter) ? Color.WHITE : MUTED, true);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(15), dp(9), dp(15), dp(9));
            chip.setBackground(roundRect(f.equals(activeFilter) ? BLUE : Color.WHITE,
                    f.equals(activeFilter) ? BLUE : BORDER, 20));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(38));
            p.setMargins(0, 0, dp(7), 0);
            row.addView(chip, p);
            chip.setOnClickListener(v -> {
                activeFilter = f;
                refreshFilterAppearance(row, filters);
                renderTasks();
            });
        }
        hsv.addView(row);
        return hsv;
    }

    private void refreshFilterAppearance(LinearLayout row, String[] filters) {
        for (int i = 0; i < row.getChildCount(); i++) {
            TextView chip = (TextView) row.getChildAt(i);
            String f = filters[i];
            boolean selected = f.equals(activeFilter);
            chip.setTextColor(selected ? Color.WHITE : MUTED);
            chip.setBackground(roundRect(selected ? BLUE : Color.WHITE, selected ? BLUE : BORDER, 20));
        }
    }

    private void refreshData() {
        allTasks = db.getAll();
        int today = 0, done = 0;
        for (TaskItem t : allTasks) {
            if (isToday(t.dueAt) && !t.completed) today++;
            if (t.completed) done++;
        }
        countAll.setText(fa(allTasks.size()));
        countToday.setText(fa(today));
        countDone.setText(fa(done));
        renderTasks();
    }

    private void renderTasks() {
        if (taskContainer == null) return;
        taskContainer.removeAllViews();
        List<TaskItem> shown = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (TaskItem t : allTasks) {
            boolean matches = true;
            if ("امروز".equals(activeFilter)) matches = isToday(t.dueAt) && !t.completed;
            else if ("عقب‌افتاده".equals(activeFilter)) matches = t.dueAt < now && !t.completed;
            else if ("انجام‌شده".equals(activeFilter)) matches = t.completed;
            if (matches && !searchText.isEmpty()) {
                String hay = (t.title + " " + safe(t.description) + " " + safe(t.category)).toLowerCase(new Locale("fa"));
                matches = hay.contains(searchText.toLowerCase(new Locale("fa")));
            }
            if (matches) shown.add(t);
        }
        if (shown.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(34), dp(20), dp(34));
            empty.setBackground(roundRect(Color.WHITE, BORDER, 16));
            TextView icon = text("✓", 28, BLUE, true);
            TextView title = text("فعلاً کاری در این فهرست نیست", 15, TEXT, true);
            TextView sub = text("با دکمه پایین، یک کار جدید ثبت کنید.", 12, MUTED, false);
            empty.addView(icon);
            empty.addView(title);
            empty.addView(sub);
            taskContainer.addView(empty, lpMatch(dp(8)));
            return;
        }
        for (TaskItem t : shown) taskContainer.addView(taskCard(t), lpMatch(dp(9)));
    }

    private View taskCard(TaskItem task) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(12), dp(10), dp(12));
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setBackground(roundRect(Color.WHITE, BORDER, 15));

        CheckBox check = new CheckBox(this);
        check.setButtonTintList(android.content.res.ColorStateList.valueOf(task.completed ? Color.rgb(42, 147, 115) : BLUE));
        check.setChecked(task.completed);
        card.addView(check, new LinearLayout.LayoutParams(dp(34), dp(44)));
        check.setOnCheckedChangeListener((buttonView, isChecked) -> {
            db.setCompleted(task.id, isChecked);
            task.completed = isChecked;
            if (isChecked) ReminderScheduler.cancel(this, task.id);
            else ReminderScheduler.schedule(this, task);
            refreshData();
        });

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(5), 0, dp(5), 0);
        body.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView title = text(task.title, 14, task.completed ? MUTED : TEXT, true);
        if (task.completed) title.setPaintFlags(title.getPaintFlags() | 16);
        body.addView(title);
        String detail = safe(task.category) + "  •  " + formatDateTime(task.dueAt);
        TextView subtitle = text(detail, 11, MUTED, false);
        subtitle.setPadding(0, dp(4), 0, 0);
        body.addView(subtitle);
        if (task.description != null && !task.description.trim().isEmpty()) {
            TextView desc = text(task.description, 11, MUTED, false);
            desc.setMaxLines(2);
            desc.setPadding(0, dp(3), 0, 0);
            body.addView(desc);
        }
        LinearLayout.LayoutParams bodyP = new LinearLayout.LayoutParams(0, -2, 1f);
        card.addView(body, bodyP);
        body.setOnClickListener(v -> showTaskDialog(task));

        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setGravity(Gravity.CENTER);
        TextView priority = text(priorityName(task.priority), 10, priorityColor(task.priority), true);
        priority.setGravity(Gravity.CENTER);
        priority.setPadding(dp(7), dp(4), dp(7), dp(4));
        priority.setBackground(roundRect(priorityBg(task.priority), priorityBg(task.priority), 10));
        side.addView(priority);
        TextView menu = text("⋮", 23, MUTED, true);
        menu.setGravity(Gravity.CENTER);
        side.addView(menu, new LinearLayout.LayoutParams(dp(34), dp(30)));
        menu.setOnClickListener(v -> showTaskMenu(v, task));
        card.addView(side, new LinearLayout.LayoutParams(dp(54), -2));
        return card;
    }

    private void showTaskMenu(View anchor, TaskItem task) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add("ویرایش");
        popup.getMenu().add("حذف");
        popup.setOnMenuItemClickListener(item -> {
            if ("ویرایش".contentEquals(item.getTitle())) showTaskDialog(task);
            else new AlertDialog.Builder(this).setTitle("حذف کار")
                    .setMessage("آیا از حذف این کار مطمئن هستید؟")
                    .setNegativeButton("انصراف", null)
                    .setPositiveButton("حذف", (d, w) -> {
                        ReminderScheduler.cancel(this, task.id);
                        db.delete(task.id);
                        refreshData();
                        toast("کار حذف شد");
                    }).show();
            return true;
        });
        popup.show();
    }

    private void showTaskDialog(TaskItem existing) {
        Calendar due = Calendar.getInstance();
        if (existing != null) due.setTimeInMillis(existing.dueAt);
        else {
            due.add(Calendar.DAY_OF_MONTH, 1);
            due.set(Calendar.HOUR_OF_DAY, 9);
            due.set(Calendar.MINUTE, 0);
            due.set(Calendar.SECOND, 0);
        }
        final Calendar selectedDate = (Calendar) due.clone();
        final int[] selectedTime = {due.get(Calendar.HOUR_OF_DAY), due.get(Calendar.MINUTE)};

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(18), dp(8), dp(18), dp(4));
        form.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        EditText title = field("عنوان کار *", existing == null ? "" : existing.title, false);
        EditText desc = field("توضیحات (اختیاری)", existing == null ? "" : safe(existing.description), true);
        form.addView(title, lpMatch(dp(10)));
        form.addView(desc, lpMatch(dp(10)));

        TextView catLabel = text("دسته‌بندی", 12, MUTED, true);
        catLabel.setPadding(0, dp(4), 0, dp(4));
        form.addView(catLabel);
        String[] categories = {"شخصی", "امور دانشگاهی", "پژوهشی", "اجرایی", "جلسات", "خانواده", "سایر"};
        Spinner category = spinner(categories);
        form.addView(category, lpMatch(dp(8)));
        if (existing != null) setSpinnerValue(category, categories, existing.category);

        TextView priLabel = text("اولویت", 12, MUTED, true);
        priLabel.setPadding(0, dp(4), 0, dp(4));
        form.addView(priLabel);
        String[] priorities = {"کم", "معمولی", "زیاد / فوری"};
        Spinner priority = spinner(priorities);
        form.addView(priority, lpMatch(dp(8)));
        if (existing != null) priority.setSelection(Math.max(0, Math.min(2, existing.priority)));

        LinearLayout dateRow = new LinearLayout(this);
        dateRow.setGravity(Gravity.CENTER_VERTICAL);
        dateRow.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Button dateButton = button("تاریخ: " + formatJalali(selectedDate.getTimeInMillis()), Color.rgb(239, 245, 249), NAVY);
        Button timeButton = button("ساعت: " + formatTime(selectedTime[0], selectedTime[1]), Color.rgb(239, 245, 249), NAVY);
        dateRow.addView(dateButton, new LinearLayout.LayoutParams(0, dp(46), 1f));
        View gap = new View(this);
        dateRow.addView(gap, new LinearLayout.LayoutParams(dp(8), 1));
        dateRow.addView(timeButton, new LinearLayout.LayoutParams(0, dp(46), 1f));
        form.addView(text("موعد انجام", 12, MUTED, true));
        form.addView(dateRow, lpMatch(dp(10)));
        dateButton.setOnClickListener(v -> showJalaliDatePicker(selectedDate, () -> dateButton.setText("تاریخ: " + formatJalali(selectedDate.getTimeInMillis()))));
        timeButton.setOnClickListener(v -> {
            TimePickerDialog dialog = new TimePickerDialog(this, (TimePicker view, int hour, int minute) -> {
                selectedTime[0] = hour;
                selectedTime[1] = minute;
                selectedDate.set(Calendar.HOUR_OF_DAY, hour);
                selectedDate.set(Calendar.MINUTE, minute);
                timeButton.setText("ساعت: " + formatTime(hour, minute));
            }, selectedTime[0], selectedTime[1], true);
            dialog.show();
        });

        CheckBox reminder = new CheckBox(this);
        reminder.setText("در زمان تعیین‌شده یادآوری کن");
        reminder.setTextSize(13);
        reminder.setTextColor(TEXT);
        reminder.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));
        reminder.setChecked(existing != null && existing.reminderAt > 0);
        form.addView(reminder, lpMatch(dp(6)));

        ScrollView scroller = new ScrollView(this);
        scroller.addView(form);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(existing == null ? "ثبت کار جدید" : "ویرایش کار")
                .setView(scroller)
                .setNegativeButton("انصراف", null)
                .setPositiveButton("ذخیره", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String taskTitle = title.getText().toString().trim();
            if (taskTitle.isEmpty()) {
                title.setError("عنوان کار را وارد کنید");
                title.requestFocus();
                return;
            }
            selectedDate.set(Calendar.HOUR_OF_DAY, selectedTime[0]);
            selectedDate.set(Calendar.MINUTE, selectedTime[1]);
            selectedDate.set(Calendar.SECOND, 0);
            selectedDate.set(Calendar.MILLISECOND, 0);
            long dueAt = selectedDate.getTimeInMillis();
            long reminderAt = reminder.isChecked() ? dueAt : 0L;
            TaskItem task = new TaskItem(existing == null ? 0 : existing.id,
                    taskTitle, desc.getText().toString().trim(),
                    String.valueOf(category.getSelectedItem()), priority.getSelectedItemPosition(),
                    dueAt, reminderAt, existing != null && existing.completed);
            if (existing == null) {
                long id = db.insert(task);
                task.id = id;
            } else {
                db.update(task);
                ReminderScheduler.cancel(this, task.id);
            }
            if (task.reminderAt > 0 && !task.completed) ReminderScheduler.schedule(this, task);
            dialog.dismiss();
            refreshData();
            toast(existing == null ? "کار جدید ثبت شد" : "تغییرات ذخیره شد");
        }));
        dialog.show();
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }

    private void showJalaliDatePicker(Calendar selected, Runnable onSelected) {
        int[] j = JalaliCalendar.fromGregorian(selected.get(Calendar.YEAR), selected.get(Calendar.MONTH) + 1, selected.get(Calendar.DAY_OF_MONTH));
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(12), dp(12), dp(12), dp(12));
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        NumberPicker day = new NumberPicker(this);
        NumberPicker month = new NumberPicker(this);
        NumberPicker year = new NumberPicker(this);
        year.setMinValue(1395);
        year.setMaxValue(1450);
        year.setValue(j[0]);
        month.setMinValue(1);
        month.setMaxValue(12);
        month.setValue(j[1]);
        day.setMinValue(1);
        day.setMaxValue(JalaliCalendar.monthLength(j[0], j[1]));
        day.setValue(j[2]);
        String[] monthNames = {"فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"};
        month.setDisplayedValues(monthNames);
        NumberPicker.OnValueChangeListener updateDay = (picker, oldVal, newVal) -> {
            int max = JalaliCalendar.monthLength(year.getValue(), month.getValue());
            day.setMaxValue(max);
            if (day.getValue() > max) day.setValue(max);
        };
        year.setOnValueChangedListener(updateDay);
        month.setOnValueChangedListener(updateDay);
        box.addView(year, new LinearLayout.LayoutParams(dp(86), dp(150)));
        box.addView(month, new LinearLayout.LayoutParams(dp(116), dp(150)));
        box.addView(day, new LinearLayout.LayoutParams(dp(70), dp(150)));
        new AlertDialog.Builder(this).setTitle("انتخاب تاریخ شمسی")
                .setView(box)
                .setNegativeButton("انصراف", null)
                .setPositiveButton("تأیید", (d, w) -> {
                    int[] g = JalaliCalendar.toGregorian(year.getValue(), month.getValue(), day.getValue());
                    selected.set(g[0], g[1] - 1, g[2]);
                    onSelected.run();
                }).show();
    }

    private void showBackupMenu() {
        String[] options = {"تهیه نسخه پشتیبان", "بازیابی از نسخه پشتیبان"};
        new AlertDialog.Builder(this).setTitle("پشتیبان‌گیری از اطلاعات")
                .setItems(options, (d, which) -> {
                    if (which == 0) createBackupFile();
                    else openBackupFile();
                }).show();
    }

    private void createBackupFile() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "Karban-Backup.json");
        startActivityForResult(intent, REQ_CREATE_BACKUP);
    }

    private void openBackupFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        startActivityForResult(intent, REQ_OPEN_BACKUP);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_CREATE_BACKUP) exportBackup(uri);
        else if (requestCode == REQ_OPEN_BACKUP) confirmImport(uri);
    }

    private void exportBackup(Uri uri) {
        try {
            JSONArray array = new JSONArray();
            for (TaskItem t : db.getAllForBackup()) {
                JSONObject o = new JSONObject();
                o.put("title", t.title);
                o.put("description", safe(t.description));
                o.put("category", safe(t.category));
                o.put("priority", t.priority);
                o.put("dueAt", t.dueAt);
                o.put("reminderAt", t.reminderAt);
                o.put("completed", t.completed);
                array.put(o);
            }
            JSONObject root = new JSONObject();
            root.put("app", "Karban");
            root.put("version", 1);
            root.put("tasks", array);
            OutputStream out = getContentResolver().openOutputStream(uri);
            if (out == null) throw new Exception("خروجی در دسترس نیست");
            out.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
            out.close();
            toast("نسخه پشتیبان با موفقیت ذخیره شد");
        } catch (Exception e) {
            toast("تهیه نسخه پشتیبان انجام نشد");
        }
    }

    private void confirmImport(Uri uri) {
        new AlertDialog.Builder(this).setTitle("بازیابی اطلاعات")
                .setMessage("با بازیابی، فهرست فعلی با اطلاعات فایل پشتیبان جایگزین می‌شود. ادامه می‌دهید؟")
                .setNegativeButton("انصراف", null)
                .setPositiveButton("بازیابی", (d, w) -> importBackup(uri)).show();
    }

    private void importBackup(Uri uri) {
        try {
            InputStream in = getContentResolver().openInputStream(uri);
            if (in == null) throw new Exception("فایل قابل خواندن نیست");
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            reader.close();
            JSONObject root = new JSONObject(sb.toString());
            JSONArray array = root.getJSONArray("tasks");
            for (TaskItem oldTask : db.getActiveReminders()) ReminderScheduler.cancel(this, oldTask.id);
            db.clearAll();
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                TaskItem t = new TaskItem(0, o.getString("title"), o.optString("description", ""),
                        o.optString("category", "سایر"), o.optInt("priority", 1),
                        o.optLong("dueAt", System.currentTimeMillis()), o.optLong("reminderAt", 0),
                        o.optBoolean("completed", false));
                long id = db.insert(t);
                t.id = id;
                if (!t.completed && t.reminderAt > System.currentTimeMillis()) ReminderScheduler.schedule(this, t);
            }
            refreshData();
            toast("اطلاعات بازیابی شد");
        } catch (Exception e) {
            toast("فایل پشتیبان معتبر نیست یا خوانده نشد");
        }
    }

    private EditText field(String hint, String value, boolean multiline) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value);
        e.setTextSize(14);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setGravity(Gravity.RIGHT | (multiline ? Gravity.TOP : Gravity.CENTER_VERTICAL));
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        e.setBackground(roundRect(Color.WHITE, BORDER, 12));
        if (multiline) {
            e.setMinLines(2);
            e.setMaxLines(4);
        } else e.setSingleLine(true);
        return e;
    }

    private Spinner spinner(String[] values) {
        Spinner s = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(adapter);
        s.setBackground(roundRect(Color.WHITE, BORDER, 12));
        return s;
    }

    private void setSpinnerValue(Spinner s, String[] values, String value) {
        for (int i = 0; i < values.length; i++) if (values[i].equals(value)) { s.setSelection(i); return; }
    }

    private Button button(String label, int bg, int fg) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(fg);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setPadding(dp(10), 0, dp(10), 0);
        b.setBackground(roundRect(bg, bg, 12));
        return b;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private GradientDrawable roundRect(int color, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        if (stroke != color) d.setStroke(dp(1), stroke);
        return d;
    }

    private LinearLayout.LayoutParams lpMatch(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(top);
        return p;
    }

    private int dp(float value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }

    private String todayJalaliLabel() {
        Calendar c = Calendar.getInstance();
        String[] days = {"یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه"};
        int dow = c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY;
        return days[dow] + "، " + formatJalali(c.getTimeInMillis());
    }

    private String formatDateTime(long millis) {
        return formatJalali(millis) + "، " + formatTime(millis);
    }

    private String formatJalali(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        int[] j = JalaliCalendar.fromGregorian(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
        String[] months = {"فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"};
        return fa(j[2]) + " " + months[j[1] - 1] + " " + fa(j[0]);
    }

    private String formatTime(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        return formatTime(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }

    private String formatTime(int hour, int minute) {
        return fa(String.format(Locale.US, "%02d:%02d", hour, minute));
    }

    private String fa(int value) { return fa(String.valueOf(value)); }
    private String fa(String value) {
        return value.replace('0', '۰').replace('1', '۱').replace('2', '۲').replace('3', '۳')
                .replace('4', '۴').replace('5', '۵').replace('6', '۶').replace('7', '۷')
                .replace('8', '۸').replace('9', '۹');
    }

    private boolean isToday(long millis) {
        Calendar a = Calendar.getInstance();
        a.setTimeInMillis(millis);
        Calendar b = Calendar.getInstance();
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    private String priorityName(int priority) {
        if (priority == 2) return "زیاد";
        if (priority == 0) return "کم";
        return "معمولی";
    }

    private int priorityColor(int priority) {
        if (priority == 2) return Color.rgb(180, 66, 66);
        if (priority == 0) return Color.rgb(94, 119, 137);
        return Color.rgb(161, 112, 31);
    }

    private int priorityBg(int priority) {
        if (priority == 2) return Color.rgb(255, 237, 237);
        if (priority == 0) return Color.rgb(238, 243, 246);
        return Color.rgb(255, 247, 229);
    }

    private String safe(String s) { return s == null ? "" : s; }

    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.NotificationManager manager = getSystemService(android.app.NotificationManager.class);
            if (manager != null) {
                android.app.NotificationChannel channel = new android.app.NotificationChannel(
                        ReminderReceiver.CHANNEL_ID, "یادآوری کارها", android.app.NotificationManager.IMPORTANCE_HIGH);
                channel.setDescription("یادآوری زمان انجام وظایف ثبت‌شده در کاربان");
                manager.createNotificationChannel(channel);
            }
        }
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
        }
    }
}
