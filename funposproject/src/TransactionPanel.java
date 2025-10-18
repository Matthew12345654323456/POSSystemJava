import java.awt.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class TransactionPanel extends JPanel {
    private JTable table;
    private DefaultTableModel model;
    private JButton btnTambahProduk, btnTambahStok, btnKurangiStok, btnHapusProduk, btnRefresh;
    private JTextField tfCari;
    int total = 0;
    public TransactionPanel() {
        setLayout(new BorderLayout());

        model = new DefaultTableModel(new Object[]{"ID", "Date", "Total", "User"}, 0);
        table = new JTable(model);

        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        tfCari = new JTextField(20);
        btnRefresh = new JButton("Refresh");
        btnTambahProduk = new JButton("Edit Transaksi");
        btnHapusProduk = new JButton("Hapus Transaksi");

        atas.add(new JLabel("Cari Transaksi:"));
        atas.add(tfCari);
        atas.add(btnRefresh);
        atas.add(btnTambahProduk);
        atas.add(btnHapusProduk);

        add(atas, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        loadProduk("");

        btnRefresh.addActionListener(e -> loadProduk(tfCari.getText()));
        btnTambahProduk.addActionListener(e -> editTransaksi());
        btnHapusProduk.addActionListener(e -> hapustransaksi());
    }





    private void loadProduk(String keyword) {
        model.setRowCount(0);
        try (Connection conn = Database.getConnection()) {
            String sql = "SELECT * FROM transactions WHERE id_transaction LIKE ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, "%" + keyword + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getInt("id_transaction"),
                        rs.getString("date"),
                        rs.getInt("total_amount"),
                        rs.getInt("user_id")
                });
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private void editTransaksi() {
        int stock = 0;
        total = 0;
        int harga = 0;
        int idprod = 0;
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih transaksi yang ingin dihapus!");
            return;
        }

        int transid = (int) model.getValueAt(row, 0);


        JComboBox product = new JComboBox<>();

        JPanel panel = new JPanel(new GridLayout(0, 2));

        panel.add(new JLabel("Product:"));
        panel.add(product);


        try (Connection conn = Database.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id_product, product_name FROM products")) {

            while (rs.next()) {
                idprod = rs.getInt("id_product");
                product.addItem(rs.getString("product_name") + "," + rs.getInt("id_product"));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }



        int result = JOptionPane.showConfirmDialog(null, panel, "Edit Transaksi", JOptionPane.OK_CANCEL_OPTION);

        if (result == JOptionPane.OK_OPTION) {

            String selected = (String) product.getSelectedItem();
            String[] split = selected.split(",");
            String sigma = split[0];
            int id = Integer.parseInt(split[1]);

            try (Connection conn = Database.getConnection();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT quantity, price FROM transaction_detail WHERE transaction_id = " + transid + " AND product_id = " + id)) {

                while (rs.next()) {
                    stock = rs.getInt("quantity");
                    harga = rs.getInt("price");

                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }

            JTextField quantity = new JTextField();
            JTextField price = new JTextField();
            quantity.setText(Integer.toString(stock));
            price.setText(Integer.toString(harga));

            panel = new JPanel(new GridLayout(0, 2));
            panel.add(new JLabel("Quantity Produk:"));
            panel.add(quantity);
            panel.add(new JLabel("Harga Awal:"));
            panel.add(price);





        result = JOptionPane.showConfirmDialog(null, panel, "Tambah Produk", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            try (Connection conn = Database.getConnection()) {
                String sql = "UPDATE transaction_detail SET quantity = ?, price = ?, subtotal = ? WHERE transaction_id = ? AND product_id = ?";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setInt(4, transid);
                ps.setInt(1, Integer.parseInt(quantity.getText()));
                ps.setInt(2, Integer.parseInt(price.getText()));
                ps.setInt(3, (Integer.parseInt(quantity.getText()) * Integer.parseInt(price.getText())));



                ps.setInt(5, id);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Produk berhasil diedit!");






            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Gagal menambah produk!");
            }
            try (Connection conn = Database.getConnection();
                 Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery("SELECT subtotal FROM transaction_detail WHERE transaction_id = " + transid)) {

                while (rs.next()) {

                    total = total + rs.getInt("subtotal");
                    System.out.println(rs.getInt("subtotal"));
                }
                System.out.println(total);
            } catch (SQLException ex) {
                ex.printStackTrace();
            }




            try (Connection conn = Database.getConnection()) {
                String sql = "UPDATE transactions SET total_amount = ? WHERE id_transaction = ? ";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setInt(2, transid);
                ps.setInt(1, total);



                ps.executeUpdate();






            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Gagal menambah produk!");
            }








        }

        }

        loadProduk("");

    }

    private void hapustransaksi() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih produk yang ingin dihapus!");
            return;
        }

        int id = (int) model.getValueAt(row, 0);
        String nama = (String) model.getValueAt(row, 1);

        int confirm = JOptionPane.showConfirmDialog(this, "Hapus produk \"" + nama + "\"?", "Konfirmasi", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            try (Connection conn = Database.getConnection()) {
                String sql = "DELETE FROM products WHERE id_product=?";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setInt(1, id);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Produk dihapus!");
                loadProduk("");
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Gagal menghapus produk!");
            }
        }
    }
}
