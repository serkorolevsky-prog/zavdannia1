package com.zavdannia.knygavidgukiv;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Stores and loads guestbook comments using SQL.
 */
public class CommentStorage {

    private static final String LOAD_COMMENTS_SQL = """
            SELECT id, author, text, created_at
            FROM comments
            ORDER BY id DESC
            """;

    private static final String SAVE_COMMENT_SQL = """
            INSERT INTO comments (author, text)
            VALUES (?, ?)
            """;

    public List<Comment> loadComments() throws SQLException {
        List<Comment> comments = new ArrayList<>();

        try (Connection dbConnection = DbManager.openConnection();
             PreparedStatement preparedStatement = dbConnection.prepareStatement(LOAD_COMMENTS_SQL);
             ResultSet resultSet = preparedStatement.executeQuery()) {

            while (resultSet.next()) {
                Comment comment = new Comment(
                        resultSet.getLong("id"),
                        resultSet.getString("author"),
                        resultSet.getString("text"),
                        resultSet.getObject("created_at", LocalDateTime.class));
                comments.add(comment);
            }
        }

        return comments;
    }

    public long saveComment(String author, String text) throws SQLException {
        try (Connection dbConnection = DbManager.openConnection();
             PreparedStatement preparedStatement = dbConnection.prepareStatement(
                     SAVE_COMMENT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            preparedStatement.setString(1, author);
            preparedStatement.setString(2, text);

            int affectedRows = preparedStatement.executeUpdate();
            if (affectedRows != 1) {
                throw new SQLException(
                        "INSERT into comments should affect exactly 1 row, but affected " + affectedRows);
            }

            try (ResultSet generatedKeys = preparedStatement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getLong(1);
                }
                throw new SQLException("INSERT into comments did not return a generated id");
            }
        }
    }
}
