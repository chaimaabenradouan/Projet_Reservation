import java.io.*;
import java.net.*;
import java.util.Date;

public class ClientHandler implements Runnable {
    static final Object LOCK = new Object();   // synchronisation des reservations
    Socket socket;
    int userId = 0;
    String user = "inconnu", role = "";

    ClientHandler(Socket s) { socket = s; }

    public void run() {
        try {
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
            while (true) {
                Request req = (Request) in.readObject();
                Response resp = traiter(req);
                out.writeObject(resp);
                out.flush();
                out.reset();
            }
        } catch (Exception e) {
            System.out.println("Client deconnecte : " + user);
        } finally {
            try { socket.close(); } catch (Exception e) { }
        }
    }

    Response traiter(Request r) {
        try {
            if (!r.action.equals("LOGIN") && userId == 0)
                return rep(r, false, "Non authentifie, reconnectez-vous", null);
            switch (r.action) {
                case "LOGIN": {
                    String[] d = (String[]) r.data;
                    Object[] u = DatabaseConnection.login(d[0], d[1]);
                    if (u == null) return rep(r, false, "Email ou mot de passe incorrect", null);
                    userId = (Integer) u[0]; user = (String) u[1]; role = (String) u[2];
                    return rep(r, true, "Bienvenue " + user, u);
                }
                case "STATS":
                    return rep(r, true, "OK", DatabaseConnection.stats());
                case "SALLES":
                    return rep(r, true, "OK", DatabaseConnection.salles());
                case "RES_LIST":
                    return rep(r, true, "OK", DatabaseConnection.reservations(userId, role.equals("ADMIN")));
                case "RES_ADD":
                case "RES_UPDATE": {
                    Reservation x = (Reservation) r.data;
                    boolean maj = r.action.equals("RES_UPDATE");
                    if (!maj) x.idUtilisateur = userId;
                    String err;
                    synchronized (LOCK) { err = DatabaseConnection.enregistrer(x, maj); }
                    return err == null ? rep(r, true, "Operation reussie", null) : rep(r, false, err, null);
                }
                case "RES_CANCEL":
                    DatabaseConnection.executer("UPDATE Reservation SET statut='ANNULEE' WHERE id=?", (Integer) r.data);
                    return rep(r, true, "Reservation annulee", null);
                case "RES_DELETE":
                    DatabaseConnection.executer("DELETE FROM Reservation WHERE id=?", (Integer) r.data);
                    return rep(r, true, "Reservation supprimee", null);
                case "SALLE_ADD":
                case "SALLE_UPDATE":
                case "SALLE_DELETE": {
                    if (!role.equals("ADMIN")) return rep(r, false, "Reserve a l'administrateur", null);
                    DatabaseConnection.salle(r.action.substring(6), (String[]) r.data);
                    return rep(r, true, "Salle : operation reussie", null);
                }
                default:
                    return rep(r, false, "Action inconnue", null);
            }
        } catch (Exception e) {
            return rep(r, false, "Erreur : " + e.getMessage(), null);
        }
    }

    Response rep(Request r, boolean ok, String msg, Object data) {
        log(user, r.action, (ok ? "SUCCES : " : "ECHEC : ") + msg);
        return new Response(ok, msg, data);
    }

    // logs.txt : date | utilisateur | operation | resultat
    static synchronized void log(String user, String op, String res) {
        try (FileWriter fw = new FileWriter("logs.txt", true)) {
            fw.write(new Date() + " | " + user + " | " + op + " | " + res + "\n");
        } catch (IOException e) { }
    }
}