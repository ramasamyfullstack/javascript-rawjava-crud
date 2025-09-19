import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.sql.*;
import java.util.*;
import com.google.gson.*; // download gson-2.x.jar for JSON support

public class SimpleRestCrud {
    private static final String URL = "jdbc:mysql://localhost:3306/crud_db";
    private static final String USER = "root";
    private static final String PASSWORD = "Rajan@123";

    private static Connection conn;

    public static void main(String[] args) throws Exception {
        // DB connection
        Class.forName("com.mysql.cj.jdbc.Driver");
        conn = DriverManager.getConnection(URL, USER, PASSWORD);
        System.out.println("Connected to DB!");

        // Start HTTP server
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // Define endpoints
        server.createContext("/users", new UserHandler());

        server.setExecutor(null);
        server.start();
        System.out.println("Server started on port 8080...");
    }

    static class User {
        int id;
        String name;
        String email;
        int age;
        String city;
    }

    static class UserHandler implements HttpHandler {
        private Gson gson = new Gson();

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // --- CORS headers ---
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            String response = "";

            try {
                // Handle preflight request
                if ("OPTIONS".equalsIgnoreCase(method)) {
                    exchange.sendResponseHeaders(204, -1);
                    return;
                }
                
                

                if (method.equals("GET") && path.equals("/users")) {
                    response = getAllUsers();
                }else if (method.equals("GET") && path.startsWith("/users/")) {
                    int id = Integer.parseInt(path.split("/")[2]);
                    response = getUserById(id);
                }else if (method.equals("POST") && path.equals("/users")) {
                    response = createUser(exchange);
                } else if (method.equals("PUT") && path.startsWith("/users/")) {
                    int id = Integer.parseInt(path.split("/")[2]);
                    response = updateUser(exchange, id);
                } else if (method.equals("DELETE") && path.startsWith("/users/")) {
                    int id = Integer.parseInt(path.split("/")[2]);
                    response = deleteUser(id);
                } else {
                    exchange.sendResponseHeaders(404, 0);
                    return;
                }
                

                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.getBytes().length);
                OutputStream os = exchange.getResponseBody();
                os.write(response.getBytes());
                os.close();

            } catch (Exception e) {
                e.printStackTrace();
                exchange.sendResponseHeaders(500, 0);
                OutputStream os = exchange.getResponseBody();
                os.write("{\"error\":\"Internal Server Error\"}".getBytes());
                os.close();
            }
        }
        
        

        private String getAllUsers() throws SQLException {
            List<User> list = new ArrayList<>();
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery("SELECT * FROM users");

            while (rs.next()) {
                User u = new User();
                u.id = rs.getInt("id");
                u.name = rs.getString("name");
                u.email = rs.getString("email");
                u.age = rs.getInt("age");
                u.city = rs.getString("city");
                list.add(u);
            }
            return gson.toJson(list);
        }
        
        
        
        private String getUserById(int id) throws SQLException {
            String sql = "SELECT * FROM users WHERE id=?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                User u = new User();
                u.id = rs.getInt("id");
                u.name = rs.getString("name");
                u.email = rs.getString("email");
                u.age = rs.getInt("age");
                u.city = rs.getString("city");
                return gson.toJson(u);
            }
            return "{\"error\":\"User not found\"}";
        }

        
        

        private String createUser(HttpExchange exchange) throws Exception {
            InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), "utf-8");
            User user = gson.fromJson(isr, User.class);

            String sql = "INSERT INTO users (name, email, age, city) VALUES (?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, user.name);
            stmt.setString(2, user.email);
            stmt.setInt(3, user.age);
            stmt.setString(4, user.city);
            stmt.executeUpdate();

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) user.id = rs.getInt(1);

            return gson.toJson(user);
        }
        
        
        

        private String updateUser(HttpExchange exchange, int id) throws Exception {
            InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), "utf-8");
            User user = gson.fromJson(isr, User.class);

            String sql = "UPDATE users SET name=?, email=?, age=?, city=? WHERE id=?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, user.name);
            stmt.setString(2, user.email);
            stmt.setInt(3, user.age);
            stmt.setString(4, user.city);
            stmt.setInt(5, id);

            int rows = stmt.executeUpdate();
            if (rows > 0) return gson.toJson(user);
            return "{\"error\":\"User not found\"}";
        }
        
        
        
        

        private String deleteUser(int id) throws Exception {
            String sql = "DELETE FROM users WHERE id=?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, id);
            int rows = stmt.executeUpdate();
            if (rows > 0) return "{\"message\":\"User deleted\"}";
            return "{\"error\":\"User not found\"}";
        }
    }
}
