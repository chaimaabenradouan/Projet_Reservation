import java.io.Serializable;

public class Reservation implements Serializable {
    private static final long serialVersionUID = 1L;
    public int id, idUtilisateur, idSalle;
    public String date, heureDebut, heureFin, motif, statut;
    public Reservation(int id, int idUtilisateur, int idSalle, String date,
                       String heureDebut, String heureFin, String motif, String statut) {
        this.id = id; this.idUtilisateur = idUtilisateur; this.idSalle = idSalle;
        this.date = date; this.heureDebut = heureDebut; this.heureFin = heureFin;
        this.motif = motif; this.statut = statut;
    }
}