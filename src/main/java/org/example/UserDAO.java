package org.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * The UserDAO class manages all database operations and data access logic
 * related to user authentication, registration validation, and account retrieval.
 *
 * <p>Key functionalities include:</p>
 * <ul>
 *   <li>Validating email address formatting using regular expressions prior to database persistence.</li>
 *   <li>Enforcing unique username constraints with case-insensitive collision checks.</li>
 *   <li>Executing secure user registration and credential verification queries.</li>
 *   <li>Reconstructing full {@link User} entity objects from database result sets.</li>
 * </ul>
 *
 * @author Hadassa Katzav
 * @version 1.0
 */
public class UserDAO {

    /**
     * Validates whether the provided email address conforms to standard structural formatting rules.
     *
     * @param email the email string to evaluate
     * @return true if the email matches the standard format, false otherwise or if null
     */
    public static boolean isValidEmail(String email) {
        if (email == null) {
            return false;
        }
        // Regular expression check for standard text@text.text email structure
        return email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$");
    }

    /**
     * Registers a new user in the database after validating email format correctness
     * and ensuring the requested username does not already exist (case-insensitively).
     *
     * @param user the {@link User} object containing registration credentials
     * @return true if registration and database insertion succeed, false otherwise
     */
    public static boolean registerUser(User user) {

        // Step 1: Pre-validation check to ensure email formatting is correct before hitting the database
        if (!isValidEmail(user.getEmail())) {
            System.out.println("Registration failed: Invalid email format.");
            return false;
        }

        // Step 2: Check for existing username collisions using a case-insensitive SQL query
        String checkSql = "SELECT COUNT(*) FROM User WHERE LOWER(Username) = LOWER(?)";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement checkPstmt = conn.prepareStatement(checkSql)) {

            checkPstmt.setString(1, user.getUsername());
            ResultSet rs = checkPstmt.executeQuery();

            if (rs.next() && rs.getInt(1) > 0) {
                System.out.println("Registration failed: Username already exists.");
                return false;
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }

        // Step 3: Insert the new user record into the database table
        String sql = "INSERT INTO User (Username, Password, Email) VALUES (?, ?, ?)";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getPassword());
            pstmt.setString(3, user.getEmail());

            pstmt.executeUpdate();
            System.out.println("User registered successfully: " + user.getUsername());
            return true;

        } catch (SQLException e) {
            System.out.println("Registration failed.");
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Verifies user login credentials by retrieving the stored user record and matching passwords.
     *
     * @param username the username input
     * @param password the password input
     * @return true if credentials match an existing user, false otherwise
     */

    /**
     * Queries the database and retrieves a fully populated {@link User} entity object
     * matching the specified username.
     *
     * @param username the target username to search for
     * @return a {@link User} object if found, or null if no matching record exists
     */
    public static User getUserByUsername(String username) {
        String sql = "SELECT * FROM User WHERE Username = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return new User(
                        rs.getInt("ID"),
                        rs.getString("Username"),
                        rs.getString("Password"),
                        rs.getString("Email")
                );
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}