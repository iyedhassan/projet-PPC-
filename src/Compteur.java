import java.util.concurrent.locks.ReentrantLock;

/**
 * ÉTAPE 6 : un compteur partagé SÛR, protégé par un ReentrantLock.
 *
 * Pourquoi un verrou ? "total += k" n'est pas une seule opération :
 *   1. lire total   2. ajouter k   3. écrire total
 * Si deux threads font ça en même temps, ils peuvent lire la même valeur,
 * et l'un des deux ajouts est perdu. Le verrou force les threads à passer
 * un par un.
 */
public class Compteur {
    private int total = 0;
    private final ReentrantLock verrou = new ReentrantLock();

    public void ajouter(int k) {
        verrou.lock();
        try {
            total += k;   // un seul thread à la fois ici
        } finally {
            verrou.unlock();
        }
    }

    public int getTotal() {
        verrou.lock();
        try {
            return total;
        } finally {
            verrou.unlock();
        }
    }
}
