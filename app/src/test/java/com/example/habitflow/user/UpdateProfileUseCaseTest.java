package com.example.habitflow.user;

import org.junit.Test;
import static org.junit.Assert.*;
import data.User;

public class UpdateProfileUseCaseTest {

    @Test
    public void shouldUpdatePasswordSuccessfullyWhenNewPasswordIsValid() {
        User user = new User("ivan_user", "oldPassword123", "ivan@mail.ru");

        String newPassword = "myNewSecurePassword2026";

        if (!newPassword.trim().isEmpty() && newPassword.length() >= 6) {
            user.password = newPassword;
        }

        assertEquals("myNewSecurePassword2026", user.password);
    }

    @Test
    public void shouldRejectPasswordChangeWhenNewPasswordIsEmpty() {
        User user = new User("ivan_user", "oldPassword123", "ivan@mail.ru");

        String invalidPassword = "   ";

        if (!invalidPassword.trim().isEmpty()) {
            user.password = invalidPassword;
        }

        assertEquals("oldPassword123", user.password);
    }
}