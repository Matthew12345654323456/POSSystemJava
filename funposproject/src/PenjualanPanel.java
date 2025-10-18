import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class PenjualanPanel extends JPanel {
    private JComboBox<String> cbProduk;
    private JTextField tfJumlah, tfHarga;
    private JButton btnTambah, btnClear, btnBayar;
    private JTable tableCart;
    private DefaultTableModel cartModel;
    private JLabel lblTotal;
    private JComboBox<String> cbCustomer;
    private JButton btnTambahCustomer;

    public PenjualanPanel() {
        setLayout(new BorderLayout());

        // === Top Panel ===
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JLabel("Penjualan"));
        add(topPanel, BorderLayout.NORTH);

        // === Left Panel ===
        JPanel leftPanel = new JPanel(new GridLayout(0, 1, 5, 5));
        leftPanel.setBorder(BorderFactory.createTitledBorder("Tambah Produk"));

        cbProduk = new JComboBox<>();
        tfJumlah = new JTextField("1");
        tfHarga = new JTextField("0");
        btnTambah = new JButton("Tambah ke Keranjang");

        loadProduk();

        leftPanel.add(new JLabel("Pilih Produk:"));
        leftPanel.add(cbProduk);
        leftPanel.add(new JLabel("Jumlah:"));
        leftPanel.add(tfJumlah);
        leftPanel.add(new JLabel("Harga Satuan:"));
        leftPanel.add(tfHarga);
        leftPanel.add(btnTambah);
        add(leftPanel, BorderLayout.WEST);

        // === Center Panel ===
        cartModel = new DefaultTableModel(new Object[]{"Produk", "Jumlah", "Harga", "Total", "ID"}, 0) {
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tableCart = new JTable(cartModel);
        tableCart.removeColumn(tableCart.getColumnModel().getColumn(4)); // Hide ID
        add(new JScrollPane(tableCart), BorderLayout.CENTER);

        // === Bottom Panel ===
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        lblTotal = new JLabel("Total: Rp 0");
        btnClear = new JButton("Clear");
        btnBayar = new JButton("Bayar");

        bottomPanel.add(lblTotal);
        bottomPanel.add(btnBayar);
        bottomPanel.add(btnClear);
        add(bottomPanel, BorderLayout.SOUTH);

        // === Actions ===
        btnTambah.addActionListener(e -> tambahProduk());
        btnClear.addActionListener(e -> clearCart());
        btnBayar.addActionListener(e -> bayar());
    }

    private void loadProduk() {
        try (Connection conn = Database.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT id_product, product_name FROM products")) {

            while (rs.next()) {
                cbProduk.addItem(rs.getString("product_name") + "," + rs.getInt("id_product"));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private void tambahProduk() {
        try {
            String selected = (String) cbProduk.getSelectedItem();
            String[] split = selected.split(",");
            String nama = split[0];
            int id = Integer.parseInt(split[1]);

            int jumlah = Integer.parseInt(tfJumlah.getText());
            double harga = Double.parseDouble(tfHarga.getText());
            double total = jumlah * harga;

            cartModel.addRow(new Object[]{nama, jumlah, harga, total, id});
            updateTotal();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Input tidak valid!", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearCart() {
        cartModel.setRowCount(0);
        updateTotal();
    }

    private void updateTotal() {
        double total = 0;
        for (int i = 0; i < cartModel.getRowCount(); i++) {
            total += (double) cartModel.getValueAt(i, 3);
        }
        lblTotal.setText("Total: Rp " + total);
    }

    private void bayar() {
        if (cartModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "Keranjang kosong!", "Peringatan", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try (Connection conn = Database.getConnection()) {
            conn.setAutoCommit(false);

            // === Insert transaksi ===
            PreparedStatement insertTransaction = conn.prepareStatement(
                    "INSERT INTO transactions (date, user_id, customer_id, total_amount) VALUES (NOW(), ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            insertTransaction.setInt(1, 1); // dummy user_id
            insertTransaction.setInt(2, 1); // dummy customer_id
            insertTransaction.setDouble(3, getTotalAmount());
            insertTransaction.executeUpdate();

            ResultSet rs = insertTransaction.getGeneratedKeys();
            rs.next();
            int transactionId = rs.getInt(1);

            PreparedStatement insertDetail = conn.prepareStatement(
                    "INSERT INTO transaction_detail (transaction_id, product_id, quantity, price, subtotal) VALUES (?, ?, ?, ?, ?)");

            for (int i = 0; i < cartModel.getRowCount(); i++) {
                int productId = (int) cartModel.getValueAt(i, 4);
                int quantity = (int) cartModel.getValueAt(i, 1);
                double price = (double) cartModel.getValueAt(i, 2);
                double subtotal = (double) cartModel.getValueAt(i, 3);

                // === Check and reduce stock ===
                if (!kurangiStok(conn, productId, quantity)) {
                    conn.rollback();
                    JOptionPane.showMessageDialog(this, "Stok tidak cukup untuk produk ID: " + productId, "Stok Habis", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                insertDetail.setInt(1, transactionId);
                insertDetail.setInt(2, productId);
                insertDetail.setInt(3, quantity);
                insertDetail.setDouble(4, price);
                insertDetail.setDouble(5, subtotal);
                insertDetail.addBatch();
            }

            insertDetail.executeBatch();
            conn.commit();

            JOptionPane.showMessageDialog(this, "Transaksi berhasil disimpan!");
            clearCart();

        } catch (SQLException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Gagal menyimpan transaksi!", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean kurangiStok(Connection conn, int idProduk, int jumlah) {
        try {
            PreparedStatement checkStock = conn.prepareStatement("SELECT stock FROM products WHERE id_product = ?");
            checkStock.setInt(1, idProduk);
            ResultSet rs = checkStock.executeQuery();

            if (rs.next()) {
                int currentStock = rs.getInt("stock");
                if (currentStock >= jumlah) {
                    PreparedStatement updateStock = conn.prepareStatement(
                            "UPDATE products SET stock = stock - ? WHERE id_product = ?");
                    updateStock.setInt(1, jumlah);
                    updateStock.setInt(2, idProduk);
                    updateStock.executeUpdate();
                    return true;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private double getTotalAmount() {
        double total = 0;
        for (int i = 0; i < cartModel.getRowCount(); i++) {
            total += (double) cartModel.getValueAt(i, 3);
        }
        return total;
    }
}
