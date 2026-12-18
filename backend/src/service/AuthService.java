package service;

import dao.UserDAO;
import model.User;

import java.sql.SQLException;
import java.util.Locale;

// Handles user authentication and input validation
public class AuthService {

    private final UserDAO userDAO = new UserDAO();

    // Validates user details and registers a new account
    public boolean register(String fullName, String email,
                            String password, String confirmPassword)
            throws SQLException {

        fullName = fullName.trim();
        email = normalizeEmail(email);

        if (fullName.isEmpty() || email.isEmpty()
                || password.isEmpty() || confirmPassword.isEmpty()) {

            throw new IllegalArgumentException(
                    "All fields are required.");
        }

        if (fullName.length() > 100) {

            throw new IllegalArgumentException(
                    "Name cannot exceed 100 characters.");
        }

        if (!isValidEmail(email)) {

            throw new IllegalArgumentException(
                    "Please enter a valid email address.");
        }

        validatePassword(password);

        if (!password.equals(confirmPassword)) {

            throw new IllegalArgumentException(
                    "Passwords do not match.");
        }

        if (userDAO.emailExists(email)) {

            throw new IllegalArgumentException(
                    "Email is already registered.");
        }

        return userDAO.registerUser(fullName, email, password);
    }

    // Validates credentials and returns the authenticated user
    public User login(String email, String password)
            throws SQLException {

        email = normalizeEmail(email);

        if (email.isEmpty() || password.isEmpty()) {

            throw new IllegalArgumentException(
                    "Email and password are required.");
        }

        if (!isValidEmail(email)) {

            throw new IllegalArgumentException(
                    "Please enter a valid email address.");
        }

        User user = userDAO.loginUser(email, password);

        if (user == null) {

            throw new IllegalArgumentException(
                    "Invalid email or password.");
        }

        return user;
    }

    // Validates password security requirements
    private void validatePassword(String password) {

        if (password.length() < 8) {

            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters.");
        }

        if (!password.matches("(?s).*[A-Z].*")) {

            throw new IllegalArgumentException(
                    "Password must contain an uppercase letter.");
        }

        if (!password.matches("(?s).*[a-z].*")) {

            throw new IllegalArgumentException(
                    "Password must contain a lowercase letter.");
        }

        if (!password.matches("(?s).*[0-9].*")) {

            throw new IllegalArgumentException(
                    "Password must contain a number.");
        }

        if (!password.matches("(?s).*\\p{Punct}.*")) {

            throw new IllegalArgumentException(
                    "Password must contain a special character.");
        }
    }

    // Converts email into a consistent format
    private String normalizeEmail(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }

    // Checks whether the email format is valid
    private boolean isValidEmail(String email) {

        return email.length() <= 150
                && email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    }
}