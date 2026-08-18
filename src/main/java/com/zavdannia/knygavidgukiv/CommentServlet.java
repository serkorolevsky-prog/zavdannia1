package com.zavdannia.knygavidgukiv;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HTTP API for guestbook comments.
 * GET /comments returns all comments as JSON, newest first.
 * POST /comments creates a new comment from form parameters "author" and "text".
 */
@WebServlet(urlPatterns = "/comments", loadOnStartup = 1)
public class CommentServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(CommentServlet.class);

    private final CommentStorage commentStorage = new CommentStorage();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void init() throws ServletException {
        try {
            DbManager.initDatabase();
        } catch (SQLException sqlException) {
            throw new ServletException("Failed to initialize the guestbook database", sqlException);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        List<Comment> comments;
        try {
            comments = commentStorage.loadComments();
        } catch (SQLException sqlException) {
            logger.error("Failed to load comments from the database", sqlException);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            return;
        }

        // jackson-databind alone cannot serialize LocalDateTime, so each comment
        // is converted to a Map with createdAt as an ISO-8601 String.
        List<Map<String, Object>> jsonComments = new ArrayList<>();
        for (Comment comment : comments) {
            Map<String, Object> jsonComment = new HashMap<>();
            jsonComment.put("id", comment.getId());
            jsonComment.put("author", comment.getAuthor());
            jsonComment.put("text", comment.getText());
            jsonComment.put("createdAt",
                    comment.getCreatedAt() == null ? null : comment.getCreatedAt().toString());
            jsonComments.add(jsonComment);
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), jsonComments);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");

        String author = request.getParameter("author");
        String text = request.getParameter("text");

        if (author == null || author.isBlank() || author.length() > 64
                || text == null || text.isBlank() || text.length() > 1000) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        long commentId;
        try {
            commentId = commentStorage.saveComment(author, text);
        } catch (SQLException sqlException) {
            logger.error("Failed to save a new comment to the database", sqlException);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            return;
        }

        logger.info("New comment: id={}, author={}, textLength={}", commentId, author, text.length());
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }
}
