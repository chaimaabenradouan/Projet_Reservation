import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.io.*;
import java.util.ArrayList;
import java.util.function.Consumer;

public class MainFrame extends JFrame {
    boolean admin;
    ArrayList<Reservation> liste = new ArrayList<>();
    JLabel stats = new JLabel("Chargement...", SwingConstants.CENTER);
    DefaultTableModel mRes = modele("ID", "Utilisateur", "Salle", "Date", "Debut", "Fin", "Motif", "Statut");
    DefaultTableModel mSal = modele("ID", "Nom", "Type", "Capacite", "Disponible");
    JTable tRes = new JTable(mRes), tSal = new JTable(mSal);
    TableRowSorter<DefaultTableModel> tri = new TableRowSorter<>(mRes);
    JTextField tfSalle = new JTextField(4), tfDate = new JTextField("2026-11-28", 8),
               tfDebut = new JTextField("09:00", 5), tfFin = new JTextField("10:00", 5),
               tfMotif = new JTextField(12), tfRech = new JTextField(12);
    JTextField tfNom = new JTextField(8), tfType = new JTextField(8), tfCap = new JTextField(4);
    JComboBox<String> cbDispo = new JComboBox<>(new String[]{"oui", "non"});

    static DefaultTableModel modele(String... cols) {
        return new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    public MainFrame(String nom, String role) {
        super("Reservation de salles - " + nom + " (" + role + ")");
        admin = role.equals("ADMIN");
        tRes.setRowSorter(tri);
        JTabbedPane tabs = new JTabbedPane();
        tabs.add("Tableau de bord", panelStats());
        tabs.add("Reservations", panelRes());
        tabs.add(admin ? "Admin - Salles" : "Salles", panelSalles());
        add(tabs);
        setSize(950, 520);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        chargerStats(); chargerRes(); chargerSalles();
    }

    // ---------- Outils ----------
    // Appel reseau dans un SwingWorker : l'interface ne se bloque pas
    void appeler(String action, Object data, Consumer<Response> suite) {
        new SwingWorker<Response, Void>() {
            protected Response doInBackground() { return ReservationClient.envoyer(new Request(action, data)); }
            protected void done() {
                try { suite.accept(get()); } catch (Exception e) { e.printStackTrace(); }
            }
        }.execute();
    }
    void msg(String m) { JOptionPane.showMessageDialog(this, m); }
    JButton bouton(String t, java.awt.event.ActionListener l) { JButton b = new JButton(t); b.addActionListener(l); return b; }
    void faire(Runnable r) { try { r.run(); } catch (Exception e) { msg("Saisie invalide : " + e.getMessage()); } }
    int idSel(JTable t) {
        int r = t.getSelectedRow();
        if (r < 0) { msg("Selectionnez une ligne"); return -1; }
        return Integer.parseInt(t.getValueAt(r, 0).toString());
    }

    // ---------- Tableau de bord ----------
    JPanel panelStats() {
        JPanel p = new JPanel(new BorderLayout());
        stats.setFont(new Font("Arial", Font.BOLD, 20));
        p.add(stats, BorderLayout.CENTER);
        p.add(bouton("Actualiser", e -> { chargerStats(); chargerRes(); chargerSalles(); }), BorderLayout.SOUTH);
        return p;
    }
    void chargerStats() {
        appeler("STATS", null, r -> {
            if (r.ok) {
                String[] s = (String[]) r.data;
                stats.setText("<html>Reservations : " + s[0] + "<br>Confirmees : " + s[1]
                        + "<br>Salles : " + s[2] + "<br>Salles disponibles : " + s[3] + "</html>");
            } else stats.setText(r.message);
        });
    }

    // ---------- Reservations ----------
    JPanel panelRes() {
        JPanel p = new JPanel(new BorderLayout());
        JPanel haut = new JPanel();
        haut.add(new JLabel("Recherche :")); haut.add(tfRech);
        haut.add(bouton("Rechercher", e -> rechercher()));
        haut.add(bouton("Export CSV", e -> exporterCSV()));
        haut.add(bouton("Sauvegarder (.dat)", e -> sauvegarder()));
        haut.add(bouton("Lire (.dat)", e -> lire()));
        haut.add(bouton("Actualiser", e -> chargerRes()));

        JPanel f = new JPanel();
        f.add(new JLabel("Salle (id)")); f.add(tfSalle);
        f.add(new JLabel("Date")); f.add(tfDate);
        f.add(new JLabel("Debut")); f.add(tfDebut);
        f.add(new JLabel("Fin")); f.add(tfFin);
        f.add(new JLabel("Motif")); f.add(tfMotif);

        JPanel bt = new JPanel();
        bt.add(bouton("Ajouter", e -> faire(() -> envoyerRes("RES_ADD", formulaire(0)))));
        bt.add(bouton("Modifier", e -> faire(() -> { int id = idSel(tRes); if (id > 0) envoyerRes("RES_UPDATE", formulaire(id)); })));
        bt.add(bouton("Annuler", e -> { int id = idSel(tRes); if (id > 0) envoyerRes("RES_CANCEL", id); }));
        bt.add(bouton("Supprimer", e -> { int id = idSel(tRes); if (id > 0) envoyerRes("RES_DELETE", id); }));

        JPanel bas = new JPanel(new GridLayout(2, 1));
        bas.add(f); bas.add(bt);

        tRes.getSelectionModel().addListSelectionListener(e -> {
            int r = tRes.getSelectedRow();
            if (r >= 0) {
                tfSalle.setText(tRes.getValueAt(r, 2).toString());
                tfDate.setText(tRes.getValueAt(r, 3).toString());
                tfDebut.setText(tRes.getValueAt(r, 4).toString());
                tfFin.setText(tRes.getValueAt(r, 5).toString());
                tfMotif.setText(tRes.getValueAt(r, 6).toString());
            }
        });
        p.add(haut, BorderLayout.NORTH);
        p.add(new JScrollPane(tRes), BorderLayout.CENTER);
        p.add(bas, BorderLayout.SOUTH);
        return p;
    }

    Reservation formulaire(int id) {
        return new Reservation(id, 0, Integer.parseInt(tfSalle.getText().trim()), tfDate.getText().trim(),
                tfDebut.getText().trim(), tfFin.getText().trim(), tfMotif.getText().trim(), "CONFIRMEE");
    }

    void envoyerRes(String action, Object data) {
        appeler(action, data, r -> { msg(r.message); if (r.ok) { chargerRes(); chargerStats(); } });
    }

    @SuppressWarnings("unchecked")
    void chargerRes() {
        appeler("RES_LIST", null, r -> {
            if (r.ok) { liste = (ArrayList<Reservation>) r.data; afficher(liste); }
            else msg(r.message);
        });
    }

    void afficher(ArrayList<Reservation> l) {
        mRes.setRowCount(0);
        for (Reservation x : l)
            mRes.addRow(new Object[]{x.id, x.idUtilisateur, x.idSalle, x.date, x.heureDebut, x.heureFin, x.motif, x.statut});
    }

    void rechercher() {
        String t = tfRech.getText();
        if (t.isEmpty()) tri.setRowFilter(null);
        else tri.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(t)));
    }

    // Export CSV
    void exporterCSV() {
        try (PrintWriter w = new PrintWriter(new FileWriter("reservations.csv"))) {
            w.println("id;idUtilisateur;idSalle;date;heureDebut;heureFin;motif;statut");
            for (Reservation x : liste)
                w.println(x.id + ";" + x.idUtilisateur + ";" + x.idSalle + ";" + x.date + ";" + x.heureDebut + ";"
                        + x.heureFin + ";" + x.motif.replace(";", " ") + ";" + x.statut);
            msg("Exporte dans reservations.csv");
        } catch (IOException e) { msg(e.getMessage()); }
    }

    // Serialisation Java (fichier binaire)
    void sauvegarder() {
        try (ObjectOutputStream o = new ObjectOutputStream(new FileOutputStream("reservations.dat"))) {
            o.writeObject(liste);
            msg("Sauvegarde dans reservations.dat");
        } catch (IOException e) { msg(e.getMessage()); }
    }

    @SuppressWarnings("unchecked")
    void lire() {
        try (ObjectInputStream i = new ObjectInputStream(new FileInputStream("reservations.dat"))) {
            liste = (ArrayList<Reservation>) i.readObject();
            afficher(liste);
            msg("Lu depuis reservations.dat (" + liste.size() + " reservations)");
        } catch (Exception e) { msg(e.getMessage()); }
    }

    // ---------- Salles (admin : ajout / modification / suppression) ----------
    JPanel panelSalles() {
        JPanel p = new JPanel(new BorderLayout());
        p.add(new JScrollPane(tSal), BorderLayout.CENTER);
        if (admin) {
            JPanel f = new JPanel();
            f.add(new JLabel("Nom")); f.add(tfNom);
            f.add(new JLabel("Type")); f.add(tfType);
            f.add(new JLabel("Capacite")); f.add(tfCap);
            f.add(cbDispo);
            f.add(bouton("Ajouter", e -> envoyerSalle("SALLE_ADD", 0)));
            f.add(bouton("Modifier", e -> { int id = idSel(tSal); if (id > 0) envoyerSalle("SALLE_UPDATE", id); }));
            f.add(bouton("Supprimer", e -> { int id = idSel(tSal); if (id > 0) envoyerSalle("SALLE_DELETE", id); }));
            p.add(f, BorderLayout.SOUTH);
            tSal.getSelectionModel().addListSelectionListener(e -> {
                int r = tSal.getSelectedRow();
                if (r >= 0) {
                    tfNom.setText(tSal.getValueAt(r, 1).toString());
                    tfType.setText(tSal.getValueAt(r, 2).toString());
                    tfCap.setText(tSal.getValueAt(r, 3).toString());
                    cbDispo.setSelectedItem(tSal.getValueAt(r, 4).toString());
                }
            });
        }
        return p;
    }

    void envoyerSalle(String action, int id) {
        String[] d = {"" + id, tfNom.getText().trim(), tfType.getText().trim(), tfCap.getText().trim(),
                      (String) cbDispo.getSelectedItem()};
        appeler(action, d, r -> { msg(r.message); if (r.ok) { chargerSalles(); chargerStats(); } });
    }

    @SuppressWarnings("unchecked")
    void chargerSalles() {
        appeler("SALLES", null, r -> {
            if (r.ok) {
                mSal.setRowCount(0);
                for (String[] s : (ArrayList<String[]>) r.data) mSal.addRow(s);
            }
        });
    }
}