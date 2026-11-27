import java.io.*;
import java.net.*;

public class ReservationClient {
    static Socket socket;
    static ObjectOutputStream out;
    static ObjectInputStream in;

    static void connecter() throws IOException {
        socket = new Socket("localhost", 5000);
        out = new ObjectOutputStream(socket.getOutputStream());
        out.flush();
        in = new ObjectInputStream(socket.getInputStream());
    }

    // Envoie une requete et attend la reponse (gere la perte de connexion)
    static synchronized Response envoyer(Request r) {
        try {
            if (socket == null || socket.isClosed()) connecter();
            out.writeObject(r);
            out.flush();
            out.reset();
            return (Response) in.readObject();
        } catch (Exception e) {
            try { if (socket != null) socket.close(); } catch (Exception x) { }
            socket = null;
            return new Response(false, "Connexion avec le serveur perdue", null);
        }
    }
}