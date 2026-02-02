package contact;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import jakarta.servlet.annotation.*;
import java.io.*;
import java.util.Date;
import java.sql.*;

@WebServlet("/contact")
public class ContactServlet extends HttpServlet {
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        // Get form data
        String name = request.getParameter("name");
        String email = request.getParameter("email");
        String message = request.getParameter("message");
        
        // Set response type
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();
        
        // Simple validation
        if (name == null || name.trim().isEmpty() || 
            email == null || email.trim().isEmpty() || 
            message == null || message.trim().isEmpty()) {
            sendErrorPage(out, "All fields are required!");
            return;
        }
        
        // Try database connection
        Connection conn = null;
        boolean dbSuccess = false;
        String dbError = "";
        
        try {
            // Load MySQL driver
            Class.forName("com.mysql.cj.jdbc.Driver");
            
            // Try to connect
            String url = "jdbc:mysql://localhost:3306/mandalay_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
            String user = "root";
            String pass = "root";
            
            conn = DriverManager.getConnection(url, user, pass);
            System.out.println("Database connected successfully!");
            
            // Create table if not exists (FIXED VERSION)
            String createTableSQL = "CREATE TABLE IF NOT EXISTS contact_messages (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "name VARCHAR(100) NOT NULL, " +
                    "email VARCHAR(100) NOT NULL, " +
                    "message TEXT NOT NULL, " +
                    "submission_date TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP" +
                    ")";
            
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(createTableSQL);
                System.out.println("Table checked/created successfully!");
            }
            
            // Insert data (explicitly include submission_date)
            String insertSQL = "INSERT INTO contact_messages (name, email, message, submission_date) VALUES (?, ?, ?, NOW())";
            try (PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {
                pstmt.setString(1, name.trim());
                pstmt.setString(2, email.trim());
                pstmt.setString(3, message.trim());
                int rows = pstmt.executeUpdate();
                
                if (rows > 0) {
                    dbSuccess = true;
                    System.out.println("Data inserted successfully!");
                }
            }
            
        } catch (ClassNotFoundException e) {
            dbError = "MySQL Driver not found: " + e.getMessage();
            e.printStackTrace();
        } catch (SQLException e) {
            dbError = "Database error: " + e.getMessage();
            e.printStackTrace();
            
            // Try to fix the table structure if error is about submission_date
            if (dbError.contains("submission_date")) {
                try {
                    if (conn != null && !conn.isClosed()) {
                        fixTableStructure(conn);
                        // Try insert again
                        if (tryInsertAgain(conn, name, email, message)) {
                            dbSuccess = true;
                            dbError = "Fixed table structure and inserted successfully!";
                        }
                    }
                } catch (SQLException ex) {
                    dbError += " | Fix attempt failed: " + ex.getMessage();
                }
            }
        } catch (Exception e) {
            dbError = "Unexpected error: " + e.getMessage();
            e.printStackTrace();
        } finally {
            if (conn != null) {
                try { conn.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
        
        // Always save to log file
        saveToLogFile(name, email, message);
        
        if (dbSuccess) {
            sendSuccessPage(out, name);
        } else {
            sendPartialSuccessPage(out, name, dbError);
        }
    }
    
    private void fixTableStructure(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            // Drop and recreate the table with correct structure
            stmt.execute("DROP TABLE IF EXISTS contact_messages");
            
            String createTableSQL = "CREATE TABLE contact_messages (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "name VARCHAR(100) NOT NULL, " +
                    "email VARCHAR(100) NOT NULL, " +
                    "message TEXT NOT NULL, " +
                    "submission_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                    ")";
            
            stmt.execute(createTableSQL);
            System.out.println("Table recreated with correct structure!");
        }
    }
    
    private boolean tryInsertAgain(Connection conn, String name, String email, String message) throws SQLException {
        String insertSQL = "INSERT INTO contact_messages (name, email, message) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {
            pstmt.setString(1, name.trim());
            pstmt.setString(2, email.trim());
            pstmt.setString(3, message.trim());
            int rows = pstmt.executeUpdate();
            return rows > 0;
        }
    }
    
    private void saveToLogFile(String name, String email, String message) {
        try {
            String logDir = getServletContext().getRealPath("/logs");
            if (logDir == null) {
                logDir = System.getProperty("user.dir") + "/logs";
            }
            
            File dir = new File(logDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            
            File logFile = new File(dir, "contacts.log");
            try (FileWriter fw = new FileWriter(logFile, true);
                 BufferedWriter bw = new BufferedWriter(fw)) {
                
                String logEntry = String.format(
                    "[%s] Name: %s | Email: %s | Message: %s%n",
                    new Date(), name, email, message
                );
                
                bw.write(logEntry);
                System.out.println("Saved to log file: " + logFile.getAbsolutePath());
            }
        } catch (Exception e) {
            System.err.println("Failed to save log file: " + e.getMessage());
        }
    }
    
    private void sendSuccessPage(PrintWriter out, String name) {
        out.println("<!DOCTYPE html>");
        out.println("<html lang=\"en\">");
        out.println("<head>");
        out.println("    <meta charset=\"UTF-8\">");
        out.println("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
        out.println("    <title>Mandalay City - Thank You</title>");
        out.println("    <link rel=\"preconnect\" href=\"https://fonts.googleapis.com\">");
        out.println("    <link rel=\"preconnect\" href=\"https://fonts.gstatic.com\" crossorigin>");
        out.println("    <link href=\"https://fonts.googleapis.com/css2?family=Playfair+Display:wght@400;500;600&family=Inter:wght@300;400;500&display=swap\" rel=\"stylesheet\">");
        out.println("    <link rel=\"stylesheet\" href=\"https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css\">");
        out.println("    <style>");
        out.println("        :root {");
        out.println("            --primary-green: #2d5016;");
        out.println("            --secondary-green: #4a7c3a;");
        out.println("            --earth-yellow: #d4a017;");
        out.println("            --glass-bg: rgba(255, 255, 255, 0.15);");
        out.println("            --glass-border: rgba(255, 255, 255, 0.2);");
        out.println("        }");
        out.println("        * { margin: 0; padding: 0; box-sizing: border-box; }");
        out.println("        body {");
        out.println("            font-family: 'Inter', sans-serif;");
        out.println("            background: linear-gradient(135deg, #f8f7f2 0%, #edebdf 100%);");
        out.println("            min-height: 100vh;");
        out.println("            display: flex;");
        out.println("            align-items: center;");
        out.println("            justify-content: center;");
        out.println("            padding: 20px;");
        out.println("        }");
        out.println("        .container {");
        out.println("            max-width: 500px;");
        out.println("            width: 100%;");
        out.println("        }");
        out.println("        .message-card {");
        out.println("            background: rgba(255, 255, 255, 0.85);");
        out.println("            backdrop-filter: blur(12px);");
        out.println("            border: 1px solid var(--glass-border);");
        out.println("            border-radius: 20px;");
        out.println("            padding: 40px;");
        out.println("            text-align: center;");
        out.println("            box-shadow: 0 15px 35px rgba(45, 80, 22, 0.15);");
        out.println("        }");
        out.println("        .success-icon {");
        out.println("            width: 80px;");
        out.println("            height: 80px;");
        out.println("            background: linear-gradient(135deg, #4a7c3a, #6b8c42);");
        out.println("            border-radius: 50%;");
        out.println("            display: flex;");
        out.println("            align-items: center;");
        out.println("            justify-content: center;");
        out.println("            margin: 0 auto 25px;");
        out.println("            font-size: 36px;");
        out.println("            color: white;");
        out.println("        }");
        out.println("        h2 {");
        out.println("            font-family: 'Playfair Display', serif;");
        out.println("            color: var(--primary-green);");
        out.println("            margin-bottom: 15px;");
        out.println("            font-size: 28px;");
        out.println("        }");
        out.println("        p {");
        out.println("            color: #2c3e2d;");
        out.println("            line-height: 1.6;");
        out.println("            margin-bottom: 10px;");
        out.println("            font-size: 16px;");
        out.println("        }");
        out.println("        .highlight {");
        out.println("            color: var(--earth-yellow);");
        out.println("            font-weight: 600;");
        out.println("        }");
        out.println("        .btn {");
        out.println("            display: inline-block;");
        out.println("            background: linear-gradient(135deg, var(--earth-yellow), #f0c040);");
        out.println("            color: var(--primary-green);");
        out.println("            text-decoration: none;");
        out.println("            padding: 14px 30px;");
        out.println("            border-radius: 12px;");
        out.println("            font-weight: 600;");
        out.println("            margin-top: 25px;");
        out.println("            transition: all 0.3s ease;");
        out.println("            border: none;");
        out.println("            cursor: pointer;");
        out.println("            font-size: 16px;");
        out.println("        }");
        out.println("        .btn:hover {");
        out.println("            transform: translateY(-3px);");
        out.println("            box-shadow: 0 10px 20px rgba(212, 160, 23, 0.3);");
        out.println("        }");
        out.println("        .info-box {");
        out.println("            background: rgba(212, 160, 23, 0.1);");
        out.println("            padding: 15px;");
        out.println("            border-radius: 10px;");
        out.println("            margin-top: 20px;");
        out.println("            border-left: 4px solid var(--earth-yellow);");
        out.println("        }");
        out.println("        .info-box p {");
        out.println("            font-size: 14px;");
        out.println("            margin-bottom: 0;");
        out.println("            color: var(--primary-green);");
        out.println("        }");
        out.println("    </style>");
        out.println("</head>");
        out.println("<body>");
        out.println("    <div class=\"container\">");
        out.println("        <div class=\"message-card\">");
        out.println("            <div class=\"success-icon\">");
        out.println("                <i class=\"fas fa-check\"></i>");
        out.println("            </div>");
        out.println("            <h2>Thank You!</h2>");
        out.println("            <p>Dear <span class=\"highlight\">" + escapeHtml(name) + "</span>, thank you for contacting us.</p>");
        out.println("            <p>Your message has been successfully received and saved to our database.</p>");
        out.println("            <p>We will get back to you as soon as possible.</p>");
        out.println("            <div class=\"info-box\">");
        out.println("                <p><i class=\"fas fa-database\"></i> Your message has been stored in our database</p>");
        out.println("                <p><i class=\"fas fa-clock\"></i> Submission time: " + new Date() + "</p>");
        out.println("            </div>");
        out.println("            <button class=\"btn\" onclick=\"window.location.href='index.html'\">");
        out.println("                <i class=\"fas fa-home\"></i> Return to Home");
        out.println("            </button>");
        out.println("        </div>");
        out.println("    </div>");
        out.println("</body>");
        out.println("</html>");
    }
    
    private void sendPartialSuccessPage(PrintWriter out, String name, String error) {
        out.println("<!DOCTYPE html>");
        out.println("<html lang=\"en\">");
        out.println("<head>");
        out.println("    <meta charset=\"UTF-8\">");
        out.println("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
        out.println("    <title>Mandalay City - Message Received</title>");
        out.println("    <style>");
        out.println("        :root {");
        out.println("            --primary-green: #2d5016;");
        out.println("            --warning-orange: #d4a017;");
        out.println("        }");
        out.println("        body {");
        out.println("            font-family: 'Inter', sans-serif;");
        out.println("            background: linear-gradient(135deg, #f8f7f2 0%, #edebdf 100%);");
        out.println("            min-height: 100vh;");
        out.println("            display: flex;");
        out.println("            align-items: center;");
        out.println("            justify-content: center;");
        out.println("            padding: 20px;");
        out.println("        }");
        out.println("        .container { max-width: 600px; width: 100%; }");
        out.println("        .card {");
        out.println("            background: rgba(255, 255, 255, 0.85);");
        out.println("            backdrop-filter: blur(12px);");
        out.println("            border: 1px solid rgba(255, 255, 255, 0.2);");
        out.println("            border-radius: 20px;");
        out.println("            padding: 30px;");
        out.println("            text-align: center;");
        out.println("            box-shadow: 0 15px 35px rgba(45, 80, 22, 0.15);");
        out.println("        }");
        out.println("        .warning-icon {");
        out.println("            width: 70px; height: 70px;");
        out.println("            background: linear-gradient(135deg, #d4a017, #f0c040);");
        out.println("            border-radius: 50%;");
        out.println("            display: flex; align-items: center; justify-content: center;");
        out.println("            margin: 0 auto 20px; font-size: 30px; color: white;");
        out.println("        }");
        out.println("        .warning-box {");
        out.println("            background: rgba(212, 160, 23, 0.1);");
        out.println("            padding: 15px; border-radius: 10px; margin: 20px 0;");
        out.println("            border-left: 4px solid var(--warning-orange);");
        out.println("        }");
        out.println("        h2 { color: var(--primary-green); margin-bottom: 15px; }");
        out.println("        p { color: #2c3e2d; line-height: 1.6; margin-bottom: 10px; }");
        out.println("        .btn {");
        out.println("            display: inline-block;");
        out.println("            background: linear-gradient(135deg, var(--primary-green), #4a7c3a);");
        out.println("            color: white; padding: 12px 25px; border-radius: 10px;");
        out.println("            text-decoration: none; margin-top: 20px; font-weight: 600;");
        out.println("        }");
        out.println("    </style>");
        out.println("</head>");
        out.println("<body>");
        out.println("    <div class=\"container\">");
        out.println("        <div class=\"card\">");
        out.println("            <div class=\"warning-icon\">");
        out.println("                <i class=\"fas fa-exclamation-triangle\"></i>");
        out.println("            </div>");
        out.println("            <h2>Message Received with Warning</h2>");
        out.println("            <p>Dear <strong>" + escapeHtml(name) + "</strong>, thank you for your message.</p>");
        out.println("            <div class=\"warning-box\">");
        out.println("                <p><strong>⚠️ Note:</strong> Your message has been saved locally, but there was a database issue.</p>");
        out.println("                <p><small>Error: " + escapeHtml(error) + "</small></p>");
        out.println("            </div>");
        out.println("            <p>We will still receive your message and get back to you soon.</p>");
        out.println("            <a href=\"index.html\" class=\"btn\">");
        out.println("                <i class=\"fas fa-home\"></i> Return to Home");
        out.println("            </a>");
        out.println("        </div>");
        out.println("    </div>");
        out.println("</body>");
        out.println("</html>");
    }
    
    private void sendErrorPage(PrintWriter out, String message) {
        out.println("<!DOCTYPE html>");
        out.println("<html lang=\"en\">");
        out.println("<head>");
        out.println("    <meta charset=\"UTF-8\">");
        out.println("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
        out.println("    <title>Mandalay City - Error</title>");
        out.println("    <style>");
        out.println("        body { font-family: Arial, sans-serif; padding: 50px; text-align: center; }");
        out.println("        .error { color: #e74c3c; }");
        out.println("        a { color: #2c3e50; text-decoration: none; padding: 10px 20px; background: #ecf0f1; border-radius: 5px; }");
        out.println("    </style>");
        out.println("</head>");
        out.println("<body>");
        out.println("    <h2 class=\"error\">❌ " + escapeHtml(message) + "</h2>");
        out.println("    <a href=\"index.html\">Return to Home</a>");
        out.println("</body>");
        out.println("</html>");
    }
    
    private String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&#39;");
    }
}