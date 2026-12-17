/**
 * Une BARRIÈRE = un point de rendez-vous entre plusieurs threads.
 *
 * Quand un thread appelle await(), il est bloqué jusqu'à ce que TOUS les
 * threads du groupe aient eux aussi appelé await(). Ensuite tout le monde
 * repart en même temps.
 *
 * Image : un groupe de randonneurs qui s'attend à chaque carrefour.
 *
 * On a trois façons de l'écrire (trois classes qui "implémentent" cette interface) :
 *   - MonitorBarrier   : avec synchronized / wait / notifyAll   (étape 3)
 *   - LockBarrier      : avec ReentrantLock / Condition         (étape 5)
 *   - SemaphoreBarrier : avec des sémaphores                    (bonus)
 */
public interface Barrier {
    void await() throws InterruptedException;
}
