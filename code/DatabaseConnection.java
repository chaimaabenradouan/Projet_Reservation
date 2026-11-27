import java.sql.*;
import java.util.ArrayList;

public class DatabaseConnection {
    static final String URL = "jdbc:mysql://localhost:3306/ReservationDB?useSSL=false&allowPublicKeyRetrieval=true";

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, "root", "");
    }

    static Time t(String s) { return Time.valueOf(s.length() == 5 ? s + ":00" : s); }

    // Authentification : retourne {id, nom, role} ou null
    public static Object[] login(String email, String mdp) throws SQLException {
        try (Connection c = getConnection();
             PreparedStatement p = c.prepareStatement("SELECT id,nom,role FROM Utilisateur WHERE email=? AND motDePasse=?")) {
            p.setString(1, email); p.setString(2, mdp);
            ResultSet r = p.executeQuery();
            if (r.next()) return new Object[]{r.getInt(1), r.getString(2), r.getString(3)};
            return null;
        }
    }

    public static ArrayList<String[]> salles() throws SQLException {
        ArrayList<String[]> l = new ArrayList<>();
        try (Connection c = getConnection(); Statement s = c.createStatement()) {
            ResultSet r = s.executeQuery("SELECT id,nom,type,capacite,disponible FROM Salle");
            while (r.next())
                l.add(new String[]{"" + r.getInt(1), r.getString(2), r.getString(3), "" + r.getInt(4), r.getBoolean(5) ? "oui" : "non"});
        }
        return l;
    }

    public static ArrayList<Reservation> reservations(int userId, boolean admin) throws SQLException {
        ArrayList<Reservation> l = new ArrayList<>();
        String sql = "SELECT id,idUtilisateur,idSalle,date,heureDebut,heureFin,motif,statut FROM Reservation"
                + (admin ? "" : " WHERE idUtilisateur=?") + " ORDER BY date,heureDebut";
        try (Connection c = getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            if (!admin) p.setInt(1, userId);
            ResultSet r = p.executeQuery();
            while (r.next()) {
                String m = r.getString(7);
                l.add(new Reservation(r.getInt(1), r.getInt(2), r.getInt(3), r.getString(4),
                        r.getString(5).substring(0, 5), r.getString(6).substring(0, 5),
                        m == null ? "" : m, r.getString(8)));
            }
        }
        return l;
    }

    // Ajout ou modification. Retourne null si OK, sinon le message d'erreur.
    // Transaction + SELECT ... FOR UPDATE : la verification du conflit est garantie par la base.
    public static String enregistrer(Reservation x, boolean update) throws SQLException {
        if (x.heureDebut.compareTo(x.heureFin) >= 0) return "Heure de fin invalide";
        try (Connection c = getConnection()) {
            c.setAutoCommit(false);
            try {
                PreparedStatement l = c.prepareStatement("SELECT disponible FROM Salle WHERE id=? FOR UPDATE");
                l.setInt(1, x.idSalle);
                ResultSet s = l.executeQuery();
                if (!s.next()) { c.rollback(); return "Salle inexistante"; }
                if (!s.getBoolean(1)) { c.rollback(); return "Salle non disponible"; }

                PreparedStatement p = c.prepareStatement(
                    "SELECT COUNT(*) FROM Reservation WHERE idSalle=? AND date=? AND statut<>'ANNULEE' AND id<>? AND heureDebut<? AND heureFin>?");
                p.setInt(1, x.idSalle); p.setDate(2, Date.valueOf(x.date)); p.setInt(3, update ? x.id : 0);
                p.setTime(4, t(x.heureFin)); p.setTime(5, t(x.heureDebut));
                ResultSet r = p.executeQuery(); r.next();
                if (r.getInt(1) > 0) { c.rollback(); return "Salle indisponible sur ce creneau (deja reservee)"; }

                PreparedStatement q;
                if (update) {
                    q = c.prepareStatement("UPDATE Reservation SET idSalle=?,date=?,heureDebut=?,heureFin=?,motif=? WHERE id=?");
                    q.setInt(1, x.idSalle); q.setDate(2, Date.valueOf(x.date));
                    q.setTime(3, t(x.heureDebut)); q.setTime(4, t(x.heureFin));
                    q.setString(5, x.motif); q.setInt(6, x.id);
                } else {
                    q = c.prepareStatement("INSERT INTO Reservation(idUtilisateur,idSalle,date,heureDebut,heureFin,motif,statut) VALUES(?,?,?,?,?,?,'CONFIRMEE')");
                    q.setInt(1, x.idUtilisateur); q.setInt(2, x.idSalle); q.setDate(3, Date.valueOf(x.date));
                    q.setTime(4, t(x.heureDebut)); q.setTime(5, t(x.heureFin)); q.setString(6, x.motif);
                }
                q.executeUpdate();
                c.commit();
                return null;
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    // Annulation (UPDATE) ou suppression (DELETE) par id
    public static void executer(String sql, int id) throws SQLException {
        try (Connection c = getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            p.executeUpdate();
        }
    }

    // CRUD salles : op = ADD, UPDATE ou DELETE ; s = {id, nom, type, capacite, disponible}
    public static void salle(String op, String[] s) throws SQLException {
        try (Connection c = getConnection()) {
            PreparedStatement p;
            if (op.equals("DELETE")) {
                p = c.prepareStatement("DELETE FROM Salle WHERE id=?");
                p.setInt(1, Integer.parseInt(s[0]));
            } else {
                if (op.equals("ADD")) p = c.prepareStatement("INSERT INTO Salle(nom,type,capacite,disponible) VALUES(?,?,?,?)");
                else p = c.prepareStatement("UPDATE Salle SET nom=?,type=?,capacite=?,disponible=? WHERE id=?");
                p.setString(1, s[1]); p.setString(2, s[2]);
                p.setInt(3, Integer.parseInt(s[3])); p.setBoolean(4, s[4].equalsIgnoreCase("oui"));
                if (op.equals("UPDATE")) p.setInt(5, Integer.parseInt(s[0]));
            }
            p.executeUpdate();
        }
    }

    public static String[] stats() throws SQLException {
        String[] q = {"SELECT COUNT(*) FROM Reservation",
                      "SELECT COUNT(*) FROM Reservation WHERE statut='CONFIRMEE'",
                      "SELECT COUNT(*) FROM Salle",
                      "SELECT COUNT(*) FROM Salle WHERE disponible=1"};
        String[] res = new String[q.length];
        try (Connection c = getConnection(); Statement s = c.createStatement()) {
            for (int i = 0; i < q.length; i++) {
                ResultSet r = s.executeQuery(q[i]); r.next(); res[i] = r.getString(1);
            }
        }
        return res;
    }
}