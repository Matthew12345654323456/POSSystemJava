import java.awt.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class StockPanel extends JPanel {
    private JTable table;
    private DefaultTableModel model;
    private JButton btnTambahProduk, btnTambahStok, btnKurangiStok, btnHapusProduk, btnRefresh;
    private JTextField tfCari;

    public StockPanel() {
        setLayout(new BorderLayout());

        model = new DefaultTableModel(new Object[]{"ID", "Nama Produk", "Stok", "Kategori"}, 0);
        table = new JTable(model);

        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        tfCari = new JTextField(20);
        btnRefresh = new JButton("Refresh");
        btnTambahProduk = new JButton("Tambah Produk");
        btnTambahStok = new JButton("Tambah Stok");
        btnKurangiStok = new JButton("Kurangi Stok");
        btnHapusProduk = new JButton("Hapus Produk");

        atas.add(new JLabel("Cari Produk:"));
        atas.add(tfCari);
        atas.add(btnRefresh);
        atas.add(btnTambahProduk);
        atas.add(btnTambahStok);
        atas.add(btnKurangiStok);
        atas.add(btnHapusProduk);

        add(atas, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        loadProduk("");

        btnRefresh.addActionListener(e -> loadProduk(tfCari.getText()));
        btnTambahProduk.addActionListener(e -> tambahProduk());
        btnTambahStok.addActionListener(e -> ubahStok(true));
        btnKurangiStok.addActionListener(e -> ubahStok(false));
        btnHapusProduk.addActionListener(e -> hapusProduk());
    }





    private void loadProduk(String keyword) {
        model.setRowCount(0);
        try (Connection conn = Database.getConnection()) {
            String sql = "SELECT * FROM products WHERE product_name LIKE ?";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, "%" + keyword + "%");
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                model.addRow(new Object[]{
                        rs.getInt("id_product"),
                        rs.getString("product_name"),
                        rs.getInt("stock"),
                        rs.getInt("category_id")
                });
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private void tambahProduk() {
        JTextField nama = new JTextField();
        JTextField stok = new JTextField();
        JComboBox kategori = new JComboBox<>();

        JPanel panel = new JPanel(new GridLayout(0, 2));
        panel.add(new JLabel("Nama Produk:")); panel.add(nama);
        panel.add(new JLabel("Stok Awal:")); panel.add(stok);
        panel.add(new JLabel("Kategori ID:")); panel.add(kategori);




        try (Connection conn = Database.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id_categories, name_categories FROM categories")) {

            while (rs.next()) {
                kategori.addItem(rs.getString("name_categories") + "," + rs.getInt("id_categories"));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }




        int result = JOptionPane.showConfirmDialog(null, panel, "Tambah Produk", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            try (Connection conn = Database.getConnection()) {
                String sql = "INSERT INTO products (product_name, stock, category_id) VALUES (?, ?, ?)";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setString(1, nama.getText());
                ps.setInt(2, Integer.parseInt(stok.getText()));

                String selected = (String) kategori.getSelectedItem();
                String[] split = selected.split(",");
                String sigma = split[0];
                int id = Integer.parseInt(split[1]);

                ps.setInt(3, id);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Produk berhasil ditambahkan!");
                loadProduk("");
            } catch (SQLException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Gagal menambah produk!");
            }
        }
    }



    private void ubahStok(boolean tambah) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Pilih produk terlebih dahulu.");
            return;
        }

        String nama = (String) model.getValueAt(row, 1);
        int id = (int) model.getValueAt(row, 0);

        JTextField jumlahField = new JTextField();
        JPanel panel = new JPanel(new GridLayout(0, 2));
        panel.add(new JLabel("Jumlah " + (tambah ? "Tambah" : "Kurangi") + " Stok untuk " + nama + ":"));
        panel.add(jumlahField);

        int result = JOptionPane.showConfirmDialog(null, panel, (tambah ? "Tambah" : "Kurangi") + " Stok", JOptionPane.OK_CANCEL_OPTION);
        if (result == JOptionPane.OK_OPTION) {
            try (Connection conn = Database.getConnection()) {
                int jumlah = Integer.parseInt(jumlahField.getText());
                if (!tambah) {
                    int currentStock = (int) model.getValueAt(row, 2);
                    if (jumlah > currentStock) {
                        JOptionPane.showMessageDialog(this, "Stok tidak mencukupi!");
                        return;
                    }
                    jumlah *= -1;
                }

                String sql = "UPDATE products SET stock = stock + ? WHERE id_product = ?";
                PreparedStatement ps = conn.prepareStatement(sql);
                ps.setInt(1, jumlah);
                ps.setInt(2, id);
                ps.executeUpdate();
                JOptionPane.showMessageDialog(this, "Stok berhasil diperbarui!");
                loadProduk("");
            } catch (SQLException | NumberFormatException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "Gagal memperbarui stok!");
            }
        }
    }

    private void hapusProduk() {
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
