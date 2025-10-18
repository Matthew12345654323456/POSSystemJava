import java.awt.*;
import javax.swing.*;

public class MainFrame extends JFrame {
    private JPanel contentPanel;

    public MainFrame() {
        setTitle("Sistem Point Of Sale");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 650);
        setLocationRelativeTo(null);

        // Membuat Menu Bar
        JMenuBar menuBar = new JMenuBar();

        // Menu Penjualan
        JMenu menuPenjualan = new JMenu("Penjualan");
        JMenuItem itemDataPenjualan = new JMenuItem("Data Penjualan");
        itemDataPenjualan.addActionListener(e -> setPanel(new PenjualanPanel()));
        menuPenjualan.add(itemDataPenjualan);

        // Menu Stock
        JMenu menuStock = new JMenu("Stock");
        JMenuItem itemDataStock = new JMenuItem("Data Stock");
        itemDataStock.addActionListener(e -> setPanel(new StockPanel()));
        menuStock.add(itemDataStock);

        // Menu Penerimaan
        JMenu menuPenerimaan = new JMenu("Transactions");
        JMenuItem itemDataPenerimaan = new JMenuItem("Data Transactions");
        itemDataPenerimaan.addActionListener(e -> setPanel(new TransactionPanel()));
        menuPenerimaan.add(itemDataPenerimaan);

        // Menu Logout
        JMenu menuLogout = new JMenu("Logout");
        JMenuItem itemLogout = new JMenuItem("Keluar");
        itemLogout.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this, "Yakin ingin logout?", "Konfirmasi Logout", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                new LoginFrame().setVisible(true);
                dispose();
            }
        });
        menuLogout.add(itemLogout);

        // Menambah semua menu ke menu bar
        menuBar.add(menuPenjualan);
        menuBar.add(menuStock);
        menuBar.add(menuPenerimaan);
        menuBar.add(menuLogout);

        setJMenuBar(menuBar);

        // Panel utama untuk menampung panel konten (CardLayout bisa juga dipakai)
        contentPanel = new JPanel(new BorderLayout());
        add(contentPanel);

        // Panel default (misal: panel Penjualan)
        setPanel(new PenjualanPanel());
    }

    // Method untuk ganti panel di tengah frame
    private void setPanel(JPanel panel) {
        contentPanel.removeAll();
        contentPanel.add(panel, BorderLayout.CENTER);
        contentPanel.revalidate();
        contentPanel.repaint();
    }
}