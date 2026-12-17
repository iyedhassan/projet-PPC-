import java.util.concurrent.Semaphore;

/**
 * BONUS : barrière écrite avec des SÉMAPHORES.
 *
 * Un sémaphore = un compteur de "jetons".
 *   - acquire() : prend un jeton ; s'il n'y en a pas, le thread attend.
 *   - release(k): rend (ou crée) k jetons, ce qui débloque k threads.
 *
 * Idée : deux "tourniquets" (portes) qui s'ouvrent l'un après l'autre.
 *   1) Tout le monde arrive. Le dernier ouvre le tourniquet 1 (donne un jeton à chacun).
 *   2) Tout le monde repart. Le dernier à repartir ouvre le tourniquet 2.
 * Le 2e tourniquet empêche un thread rapide de faire un tour d'avance
 * et de reprendre un jeton destiné à un autre (la barrière est réutilisable).
 */
public class SemaphoreBarrier implements Barrier {
    private final int parties;
    private int count = 0;

    private final Semaphore mutex = new Semaphore(1);       // protège "count" (1 seul thread à la fois)
    private final Semaphore tourniquet1 = new Semaphore(0); // fermé au départ
    private final Semaphore tourniquet2 = new Semaphore(0); // fermé au départ

    public SemaphoreBarrier(int parties) { this.parties = parties; }

    public void await() throws InterruptedException {
        // --- Partie 1 : attendre que tout le monde soit arrivé ---
        mutex.acquire();
        count++;
        if (count == parties) tourniquet1.release(parties); // le dernier ouvre la porte 1 pour tous
        mutex.release();
        tourniquet1.acquire(); // chacun passe la porte 1 en prenant un jeton

        // --- Partie 2 : attendre que tout le monde soit passé (pour réutiliser la barrière) ---
        mutex.acquire();
        count--;
        if (count == 0) tourniquet2.release(parties);       // le dernier ouvre la porte 2 pour tous
        mutex.release();
        tourniquet2.acquire();
    }
}
