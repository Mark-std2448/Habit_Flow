package logic;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import data.AppDatabase;
import data.User;
import data.UserDao;
import com.google.firebase.auth.FirebaseAuth;

public class AuthManager {
    private static AuthManager instance;
    private final UserDao userDao;
    private User currentUser;
    public interface AuthCallback {
        void onResult(boolean success, String error);
    }

    private AuthManager(Context context) {
        AppDatabase db = AppDatabase.getInstance(context);
        this.userDao = db.userDao();
    }

    public static synchronized AuthManager getInstance(Context context) {
        if (instance == null) {
            instance = new AuthManager(context);
        }
        return instance;
    }

    public boolean registerUser(String username, String password, String email) {
        if (username == null || username.trim().isEmpty() ||
                password == null || password.isEmpty() ||
                email == null || email.trim().isEmpty()) {
            return false;
        }

        if (userDao.getUserByName(username.trim()) != null) {
            return false;
        }

        String cleanEmail = email.trim().toLowerCase();
        if (userDao.getUserByEmail(cleanEmail) != null) {
            return false;
        }

        User newUser = new User(username.trim(), password, cleanEmail);
        long id = userDao.insert(newUser);
        newUser.userId = (int) id;

        try {
            FirebaseAuth.getInstance()
                    .createUserWithEmailAndPassword(cleanEmail, password)
                    .addOnSuccessListener(authResult -> {
                        if (authResult.getUser() != null) {
                            authResult.getUser().sendEmailVerification()
                                    .addOnCompleteListener(task -> {
                                    });
                        }
                    })
                    .addOnFailureListener(e -> e.printStackTrace());
        } catch (Exception e) {
            e.printStackTrace();
        }

        this.currentUser = newUser;
        return true;
    }

    public void loginUser(String emailOrUsername, String password, AuthCallback callback) {
        if (emailOrUsername == null || emailOrUsername.trim().isEmpty() || password == null || password.isEmpty()) {
            callback.onResult(false, "Заполните все поля");
            return;
        }

        String input = emailOrUsername.trim();

        new Thread(() -> {
            String targetEmail;

            if (!input.contains("@")) {
                User localUser = userDao.getUserByName(input);
                if (localUser != null && localUser.email != null) {
                    targetEmail = localUser.email.toLowerCase();
                } else {
                    new Handler(Looper.getMainLooper()).post(() ->
                            callback.onResult(false, "Пользователь с таким логином не найден")
                    );
                    return;
                }
            } else {
                targetEmail = input.toLowerCase();
            }

            String finalEmail = targetEmail;
            FirebaseAuth.getInstance()
                    .signInWithEmailAndPassword(finalEmail, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            new Thread(() -> {
                                User localUser = userDao.getUserByEmail(finalEmail);

                                if (localUser == null) {
                                    String defaultName = finalEmail.split("@")[0];
                                    localUser = new User(defaultName, password, finalEmail);
                                    long id = userDao.insert(localUser);
                                    localUser.userId = (int) id;
                                }

                                this.currentUser = localUser;

                                new Handler(Looper.getMainLooper()).post(() ->
                                        callback.onResult(true, null)
                                );
                            }).start();
                        } else {
                            String err = task.getException() != null ? task.getException().getMessage() : "Неверный пароль";
                            callback.onResult(false, err);
                        }
                    });
        }).start();
    }

    public void logout() {
        try {
            FirebaseAuth.getInstance().signOut();
        } catch (Exception e) {
            e.printStackTrace();
        }
        this.currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }
}