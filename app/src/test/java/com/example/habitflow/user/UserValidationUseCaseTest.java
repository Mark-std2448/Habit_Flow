package com.example.habitflow.user;

import org.junit.Test;
import static org.junit.Assert.*;
import data.User;

public class UserValidationUseCaseTest {

    @Test
    public void shouldCreateUserObjectSuccessfullyWhenCredentialsProvided() {
        User user = new User("test_user", "securePassword123", "test@mail.ru");

        assertEquals("test_user", user.username);
        assertEquals("securePassword123", user.password);
    }

    @Test
    public void shouldAllowEmptyPasswordOnInitializationStage() {
        User user = new User("test_user_empty", "", "empty@mail.ru");

        assertEquals("", user.password);
    }
}