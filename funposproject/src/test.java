import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class test {
    public static void main(String[] args) {
        int total = 0;
        try (Connection conn = Database.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT subtotal FROM transaction_detail WHERE transaction_id = 11")) {

            while (rs.next()) {
                total = total + rs.getInt("subtotal");
                System.out.println(rs.getInt("subtotal"));
            }
            System.out.println(total);
        } catch (SQLException ex) {
            ex.printStackTrace();
        }




    }
}
