package com.example.habitflow.note;

import org.junit.Test;
import static org.junit.Assert.*;
import data.HabitNote;

public class ManageNoteUseCaseTest {

    @Test
    public void shouldCreateNoteWithCorrectAttributes() {
        int targetHabitId = 42;
        String dateKey = "30.05.2026";
        String sampleText = "Пропустил тренировку, болела голова";

        HabitNote note = new HabitNote(targetHabitId, dateKey, sampleText);

        assertEquals(targetHabitId, note.habitId);
        assertEquals(dateKey, note.dayKey);
        assertEquals(sampleText, note.noteText);
    }

    @Test
    public void shouldAllowEmptyNoteTextForStatusClearing() {
        HabitNote emptyNote = new HabitNote(1, "30.05.2026", "");

        assertEquals("", emptyNote.noteText);
    }
}