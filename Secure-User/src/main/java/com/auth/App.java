package com.auth;

import static spark.Spark.*;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.jsonwebtoken.JwtException;

/**
 * Main application class - Secure Authentication System
 */
public class App {
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public static void main(String[] args) {
        // Initialize database
        DatabaseManager.initializeDatabase();

        // Set port
        port(8080);

        // Enable CORS
        enableCORS();

        // Serve static files
        staticFiles.location("/public");

        // Authentication Routes
        setupAuthRoutes();

        // Protected Routes
        setupProtectedRoutes();

        System.out.println("Server started on http://localhost:8080");
    }

    /**
     * Setup authentication routes (register, login, logout)
     */
    private static void setupAuthRoutes() {
        // Register endpoint
        post("/api/auth/register", (req, res) -> {
            res.type("application/json");
            
            AuthRequest authRequest = gson.fromJson(req.body(), AuthRequest.class);

            // Validate input
            String usernameError = ValidationUtils.validateUsername(authRequest.getUsername());
            if (usernameError != null) {
                res.status(400);
                return gson.toJson(new AuthResponse(false, usernameError));
            }

            String emailError = ValidationUtils.validateEmail(authRequest.getEmail());
            if (emailError != null) {
                res.status(400);
                return gson.toJson(new AuthResponse(false, emailError));
            }

            String passwordError = ValidationUtils.validatePassword(authRequest.getPassword());
            if (passwordError != null) {
                res.status(400);
                return gson.toJson(new AuthResponse(false, passwordError));
            }

            // Verify passwords match
            if (!authRequest.getPassword().equals(authRequest.getConfirmPassword())) {
                res.status(400);
                return gson.toJson(new AuthResponse(false, "Passwords do not match"));
            }

            // Check if username already exists
            if (DatabaseManager.findUserByUsername(authRequest.getUsername()).isPresent()) {
                res.status(400);
                return gson.toJson(new AuthResponse(false, "Username already exists"));
            }

            // Check if email already exists
            if (DatabaseManager.findUserByEmail(authRequest.getEmail()).isPresent()) {
                res.status(400);
                return gson.toJson(new AuthResponse(false, "Email already exists"));
            }

            // Hash password and create user
            String passwordHash = PasswordUtils.hashPassword(authRequest.getPassword());
            User newUser = new User(authRequest.getUsername(), authRequest.getEmail(), passwordHash);

            // Save to database
            if (DatabaseManager.registerUser(newUser)) {
                res.status(201);
                return gson.toJson(new AuthResponse(true, "User registered successfully"));
            } else {
                res.status(500);
                return gson.toJson(new AuthResponse(false, "Failed to register user"));
            }
        });

        // Login endpoint
        post("/api/auth/login", (req, res) -> {
            res.type("application/json");
            
            AuthRequest loginRequest = gson.fromJson(req.body(), AuthRequest.class);

            // Validate input
            if (loginRequest.getUsername() == null || loginRequest.getUsername().isEmpty()) {
                res.status(400);
                return gson.toJson(new AuthResponse(false, "Username is required"));
            }

            if (loginRequest.getPassword() == null || loginRequest.getPassword().isEmpty()) {
                res.status(400);
                return gson.toJson(new AuthResponse(false, "Password is required"));
            }

            // Find user by username
            java.util.Optional<User> userOptional = DatabaseManager.findUserByUsername(loginRequest.getUsername());
            
            if (!userOptional.isPresent()) {
                res.status(401);
                return gson.toJson(new AuthResponse(false, "Invalid username or password"));
            }

            User user = userOptional.get();

            // Verify password
            if (!PasswordUtils.verifyPassword(loginRequest.getPassword(), user.getPasswordHash())) {
                res.status(401);
                return gson.toJson(new AuthResponse(false, "Invalid username or password"));
            }

            // Generate JWT token
            String token = JwtUtils.generateToken(user.getId(), user.getUsername());

            res.status(200);
            return gson.toJson(new AuthResponse(true, "Login successful", token, user));
        });

        // Verify token endpoint
        post("/api/auth/verify", (req, res) -> {
            res.type("application/json");
            
            String authHeader = req.headers("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                res.status(401);
                return gson.toJson(new AuthResponse(false, "Missing or invalid token"));
            }

            String token = authHeader.substring(7);

            try {
                int userId = JwtUtils.getUserIdFromToken(token);
                java.util.Optional<User> userOptional = DatabaseManager.findUserById(userId);
                
                if (userOptional.isPresent()) {
                    res.status(200);
                    return gson.toJson(new AuthResponse(true, "Token is valid", token, userOptional.get()));
                } else {
                    res.status(401);
                    return gson.toJson(new AuthResponse(false, "User not found"));
                }
            } catch (JwtException e) {
                res.status(401);
                return gson.toJson(new AuthResponse(false, "Invalid or expired token"));
            }
        });
    }

    /**
     * Setup protected routes (accessible only with valid JWT token)
     */
    private static void setupProtectedRoutes() {
        // Get user profile - Protected route
        get("/api/users/profile", (req, res) -> {
            res.type("application/json");
            
            String authHeader = req.headers("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                res.status(401);
                return gson.toJson(new AuthResponse(false, "Missing or invalid token"));
            }

            String token = authHeader.substring(7);

            try {
                int userId = JwtUtils.getUserIdFromToken(token);
                java.util.Optional<User> userOptional = DatabaseManager.findUserById(userId);
                
                if (userOptional.isPresent()) {
                    User user = userOptional.get();
                    res.status(200);
                    // Don't send password hash in response
                    user.setPasswordHash(null);
                    return gson.toJson(new AuthResponse(true, "User profile retrieved", null, user));
                } else {
                    res.status(404);
                    return gson.toJson(new AuthResponse(false, "User not found"));
                }
            } catch (JwtException e) {
                res.status(401);
                return gson.toJson(new AuthResponse(false, "Invalid or expired token"));
            }
        });

        // Protected dashboard endpoint
        get("/api/dashboard", (req, res) -> {
            res.type("application/json");
            
            String authHeader = req.headers("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                res.status(401);
                return gson.toJson(new AuthResponse(false, "Missing or invalid token. Access denied."));
            }

            String token = authHeader.substring(7);

            try {
                String username = JwtUtils.getUsernameFromToken(token);
                res.status(200);
                return "{ \"message\": \"Welcome to dashboard, " + username + "!\", \"success\": true }";
            } catch (JwtException e) {
                res.status(401);
                return gson.toJson(new AuthResponse(false, "Invalid or expired token. Access denied."));
            }
        });
    }

    /**
     * Enable CORS headers
     */
    private static void enableCORS() {
        before((request, response) -> {
            response.header("Access-Control-Allow-Origin", "*");
            response.header("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            response.header("Access-Control-Allow-Headers", "Content-Type, Authorization");
        });

        options("/*", (request, response) -> {
            String accessControlRequestHeaders = request.headers("Access-Control-Request-Headers");
            if (accessControlRequestHeaders != null) {
                response.header("Access-Control-Allow-Headers", accessControlRequestHeaders);
            }
            return "OK";
        });
    }
}
