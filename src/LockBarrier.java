import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * ÉTAPE 5 : la même barrière que MonitorBarrier, mais avec un ReentrantLock.
 *
 * Correspondance avec le moniteur :
 *   synchronized   ->  verrou.lock() ... verrou.unlock()   (unlock dans un finally)
 *   wait()         ->  condition.await()
 *   notifyAll()    ->  condition.signalAll()
 *
 * Le "finally" garantit que le verrou est TOUJOURS rendu, même si une
 * exception arrive (sinon les autres threads resteraient bloqués pour toujours).
 */
public class LockBarrier implements Barrier {
    private final int parties;
    private int count = 0;
    private int generation = 0;

    private final ReentrantLock verrou = new ReentrantLock();
    // Une Condition = une "salle d'attente" liée au verrou.
    private final Condition tourFini = verrou.newCondition();

    public LockBarrier(int parties) { this.parties = parties; }

    public void await() throws InterruptedException {
        verrou.lock();              // = entrer dans le bloc synchronized
        try {
            int monTour = generation;
            count++;
            if (count == parties) {
                // dernier arrivé : on ouvre la barrière
                count = 0;
                generation++;
                tourFini.signalAll();   // = notifyAll()
            } else {
                while (generation == monTour) {
                    tourFini.await();   // = wait() : dort et libère le verrou
                }
            }
        } finally {
            verrou.unlock();        // = sortir du bloc synchronized
        }
    }
}
