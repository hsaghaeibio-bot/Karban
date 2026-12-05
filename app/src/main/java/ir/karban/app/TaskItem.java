package ir.karban.app;

public class TaskItem {
    public long id;
    public String title;
    public String description;
    public String category;
    public int priority; // 0=low, 1=normal, 2=high
    public long dueAt;
    public long reminderAt;
    public boolean completed;

    public TaskItem(long id, String title, String description, String category,
                    int priority, long dueAt, long reminderAt, boolean completed) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.category = category;
        this.priority = priority;
        this.dueAt = dueAt;
        this.reminderAt = reminderAt;
        this.completed = completed;
    }
}
