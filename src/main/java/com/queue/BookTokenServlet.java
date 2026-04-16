package com.queue;

import java.io.IOException;
import java.sql.*;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;

@WebServlet("/bookToken")
public class BookTokenServlet extends HttpServlet {

    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String name         = request.getParameter("name");
        String serviceType  = request.getParameter("service_type");
        String priority     = request.getParameter("priority");

        if (name == null || name.trim().isEmpty() || serviceType == null || serviceType.trim().isEmpty()) {
            request.setAttribute("error", "Please fill all fields.");
            request.getRequestDispatcher("/jsp/home.jsp").forward(request, response);
            return;
        }

        try {
            Connection con = DBConnection.getConnection();

            // Priority tokens go to front, normal tokens go to back
            int token;
            if (!priority.equals("Normal")) {
                // Assign a low token number (priority) — find current min and subtract 1
                Statement st = con.createStatement();
                ResultSet rs = st.executeQuery("SELECT MIN(token_number) FROM tokens WHERE status='Waiting'");
                token = 1;
                if (rs.next() && rs.getInt(1) > 1) {
                    token = rs.getInt(1) - 1;
                } else {
                    // fallback: use max+1 if no waiting tokens or min is already 1
                    rs = st.executeQuery("SELECT MAX(token_number) FROM tokens");
                    if (rs.next()) token = rs.getInt(1) + 1;
                }
            } else {
                Statement st = con.createStatement();
                ResultSet rs = st.executeQuery("SELECT MAX(token_number) FROM tokens");
                token = 1;
                if (rs.next()) token = rs.getInt(1) + 1;
            }

            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO tokens(name, token_number, service_type, priority, status) VALUES(?,?,?,?,'Waiting')"
            );
            ps.setString(1, name.trim());
            ps.setInt(2, token);
            ps.setString(3, serviceType);
            ps.setString(4, priority);
            ps.executeUpdate();

            // Count position
            Statement st2 = con.createStatement();
            ResultSet rs2 = st2.executeQuery(
                "SELECT COUNT(*) FROM tokens WHERE status='Waiting' AND token_number <= " + token
            );
            int position = 1;
            if (rs2.next()) position = rs2.getInt(1);

            con.close();

            // Forward to token slip page
            request.setAttribute("tokenNumber", token);
            request.setAttribute("name", name.trim());
            request.setAttribute("serviceType", serviceType);
            request.setAttribute("priority", priority);
            request.setAttribute("position", position);
            request.getRequestDispatcher("/jsp/tokenSlip.jsp").forward(request, response);

        } catch (Exception e) {
            e.printStackTrace();
            request.setAttribute("error", "Server error. Please try again.");
            request.getRequestDispatcher("/jsp/home.jsp").forward(request, response);
        }
    }
}
