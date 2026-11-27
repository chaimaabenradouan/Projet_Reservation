import javax.swing.*;
import java.awt.*;

public class LoginFrame extends JFrame {
    JTextField email = new JTextField("admin@test.com");
    JPasswordField mdp = new JPasswordField();

    public LoginFrame() {
        super("Authentification");
        setLayout(new GridLayout(3, 2, 5, 5));
        add(new JLabel(" Email :")); add(email);
        add(new JLabel(" Mot de passe :")); add(mdp);
        JButton b = new JButton("Connexion");
        add(new JLabel()); add(b);
        b.addActionListener(e -> connexion(b));
        setSize(350, 150);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
    }

    void connexion(JButton b) {
        b.setEnabled(false);
        String[] d = {email.getText().trim(), new String(mdp.getPassword())};
        new SwingWorker<Response, Void>() {
            protected Response doInBackground() {
                return ReservationClient.envoyer(new Request("LOGIN", d));
            }
            protected void done() {
                b.setEnabled(true);
                try {
                    Response r = get();
                    if (r.ok) {
                        Object[] u = (Object[]) r.data;
                        new MainFrame((String) u[1], (String) u[2]).setVisible(true);
                        dispose();
                    } else JOptionPane.showMessageDialog(LoginFrame.this, r.message);
                } catch (Exception ex) { ex.printStackTrace(); }
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}