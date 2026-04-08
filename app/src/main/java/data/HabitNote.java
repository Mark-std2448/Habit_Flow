package data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "habit_notes")
public class HabitNote {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int habitId;
    public String dayKey;
    public String noteText;

    public HabitNote(int habitId, String dayKey, String noteText) {
        this.habitId = habitId;
        this.dayKey = dayKey;
        this.noteText = noteText;
    }
}