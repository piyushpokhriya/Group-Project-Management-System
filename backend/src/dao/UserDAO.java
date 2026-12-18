package dao;

import config.DatabaseConnection;
import model.User;
import util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// Handles database operations related to users
public class UserDAO {

    // Registers a new user in the database
    public boolean registerUser(String fullName, String email,
                                String password) throws SQLException {

        String sql = "INSERT INTO users "
                + "(full_name, email, password_hash) "
                + "VALUES (?, ?, ?)";

        String passwordHash = PasswordUtil.hashPassword(password);

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, fullName);
            statement.setString(2, email);
            statement.setString(3, passwordHash);

            return statement.executeUpdate() > 0;
        }
    }

    // Checks whether an email is already registered
    public boolean emailExists(String email) throws SQLException {

        String sql = "SELECT user_id FROM users WHERE email = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    // Verifies login credentials and returns the authenticated user
    public User loginUser(String email, String password)
            throws SQLException {

        String sql = "SELECT user_id, full_name, email, password_hash "
                + "FROM users WHERE email = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    String storedHash = result.getString("password_hash");

                    // Compare the entered password with the stored hash
                    if (PasswordUtil.verifyPassword(password, storedHash)) {

                        return new User(
                                result.getInt("user_id"),
                                result.getString("full_name"),
                                result.getString("email")
                        );
                    }
                }
            }
        }

        return null;
    }
}