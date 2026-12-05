package ir.karban.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class TaskDb extends SQLiteOpenHelper {
    private static final String DB_NAME = "karban.db";
    private static final int DB_VERSION = 1;

    public TaskDb(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE tasks (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "title TEXT NOT NULL," +
                "description TEXT," +
                "category TEXT," +
                "priority INTEGER NOT NULL DEFAULT 1," +
                "due_at INTEGER NOT NULL," +
                "reminder_at INTEGER NOT NULL DEFAULT 0," +
                "completed INTEGER NOT NULL DEFAULT 0)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) { }

    public long insert(TaskItem task) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = values(task);
        return db.insert("tasks", null, v);
    }

    public void update(TaskItem task) {
        getWritableDatabase().update("tasks", values(task), "id=?", new String[]{String.valueOf(task.id)});
    }

    public void setCompleted(long id, boolean completed) {
        ContentValues v = new ContentValues();
        v.put("completed", completed ? 1 : 0);
        getWritableDatabase().update("tasks", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void delete(long id) {
        getWritableDatabase().delete("tasks", "id=?", new String[]{String.valueOf(id)});
    }

    public void clearAll() {
        getWritableDatabase().delete("tasks", null, null);
    }

    public List<TaskItem> getAll() {
        return query("SELECT * FROM tasks ORDER BY completed ASC, due_at ASC, priority DESC", null);
    }

    public List<TaskItem> getActiveReminders() {
        return query("SELECT * FROM tasks WHERE completed=0 AND reminder_at>0", null);
    }

    public List<TaskItem> getAllForBackup() {
        return query("SELECT * FROM tasks ORDER BY id ASC", null);
    }

    public void insertImported(TaskItem task) {
        insert(task);
    }

    private List<TaskItem> query(String sql, String[] args) {
        List<TaskItem> result = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(sql, args);
        try {
            while (c.moveToNext()) {
                result.add(new TaskItem(
                        c.getLong(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("title")),
                        c.getString(c.getColumnIndexOrThrow("description")),
                        c.getString(c.getColumnIndexOrThrow("category")),
                        c.getInt(c.getColumnIndexOrThrow("priority")),
                        c.getLong(c.getColumnIndexOrThrow("due_at")),
                        c.getLong(c.getColumnIndexOrThrow("reminder_at")),
                        c.getInt(c.getColumnIndexOrThrow("completed")) == 1
                ));
            }
        } finally {
            c.close();
        }
        return result;
    }

    private ContentValues values(TaskItem task) {
        ContentValues v = new ContentValues();
        v.put("title", task.title);
        v.put("description", task.description);
        v.put("category", task.category);
        v.put("priority", task.priority);
        v.put("due_at", task.dueAt);
        v.put("reminder_at", task.reminderAt);
        v.put("completed", task.completed ? 1 : 0);
        return v;
    }
}
