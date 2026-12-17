/**
 * ÉTAPE 3 : barrière écrite avec un MONITEUR.
 *
 * Rappel : en Java, chaque objet est un moniteur.
 *   - synchronized : un seul thread à la fois peut exécuter la méthode
 *                    (les autres font la queue devant la porte).
 *   - wait()       : le thread s'endort ET libère le moniteur,
 *                    pour laisser entrer les autres.
 *   - notifyAll()  : réveille tous les threads endormis par wait() sur cet objet.
 */
public class MonitorBarrier implements Barrier {
    private final int parties;   // nombre de threads attendus au rendez-vous
    private int count = 0;       // combien de threads sont déjà arrivés dans ce tour
    private int generation = 0;  // numéro du tour (la barrière sert 200 fois : 2 par pas x 100 pas)

    public MonitorBarrier(int parties) { this.parties = parties; }

    public synchronized void await() throws InterruptedException {
        // Je retiens le numéro du tour dans lequel je suis arrivé.
        int monTour = generation;
        count++; // je signale que je suis arrivé

        if (count == parties) {
            // Je suis le DERNIER arrivé : tout le monde est là.
            count = 0;          // on remet le compteur à zéro pour le prochain tour
            generation++;       // on passe au tour suivant
            notifyAll();        // on réveille tous ceux qui attendent
        } else {
            // Je ne suis pas le dernier : je dors tant que MON tour n'est pas terminé.
            // On utilise "while" et pas "if" car un thread peut se réveiller
            // sans raison (réveil intempestif / "spurious wakeup") : il doit
            // donc revérifier la condition après chaque réveil.
            while (generation == monTour) {
                wait();
            }
        }
    }
}
