package data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "habits")
public class Habit {

    @PrimaryKey(autoGenerate = true)
    public int id;

    public int userId;
    public String name;
    public int targetCount;
    public String category;
    public String endDate;
    public boolean isArchived;

    public boolean hasNotification;
    public String notificationTime;

    public Habit(int userId, String name, int targetCount, String category, String endDate) {
        this.userId = userId;
        this.name = name;
        this.targetCount = targetCount > 0 ? targetCount : 1;
        this.category = category.trim().isEmpty() ? "Общее" : category.trim();
        this.endDate = endDate.trim();
        this.isArchived = false;
        this.hasNotification = false;
        this.notificationTime = "";
    }
}