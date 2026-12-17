# Projet PPC : simulation de particules

## Fichiers

| Fichier | Rôle |
|---|---|
| `Simulation.java` | Code fourni (non modifié) : la physique |
| `Sequentiel.java` | Code fourni : version séquentielle (étape 1) |
| `Barrier.java` | Interface d'une barrière (`await()`) |
| `MonitorBarrier.java` | Barrière avec `synchronized` / `wait` / `notifyAll` (étape 3) |
| `LockBarrier.java` | Barrière avec `ReentrantLock` / `Condition` (étape 5) |
| `SemaphoreBarrier.java` | Barrière avec des sémaphores (bonus) |
| `Worker.java` | Thread persistant qui fait les 100 pas sur son bloc (étapes 3 à 6) |
| `Compteur.java` | Compteur partagé protégé par un verrou (étape 6) |
| `Main.java` | Lance toutes les étapes et affiche l'écart avec la référence et le temps |

Lancer : exécuter `Main` dans IntelliJ (ou `javac -encoding UTF-8 -d out src/*.java` puis `java -cp out Main`).

## Réponses aux questions

**Étape 2 : pourquoi attendre tous les threads avant `updatePositions` ?**
`computeAccelerations` lit les positions de **toutes** les particules. Si le main déplaçait
les particules alors qu'un thread calcule encore, ce thread lirait des positions déjà
modifiées : certaines du pas `k`, d'autres du pas `k+1`. Le résultat serait faux. `join()`
garantit que tous les calculs sont terminés avant de déplacer quoi que ce soit.

**Étape 3 : pourquoi `while` et non `if` autour de `wait()` ?**
Un thread peut se réveiller sans qu'on l'ait appelé (réveil intempestif, ou *spurious wakeup*),
ou être réveillé alors que la condition est redevenue fausse. Avec `while`, il revérifie
la condition (`generation == monTour`) à chaque réveil et se rendort si son tour n'est pas fini.

**Étape 3 : pourquoi `notifyAll()` et non `notify()` ?**
`notify()` ne réveille **qu'un seul** thread. Les autres resteraient endormis pour toujours
(blocage). Tous les threads doivent repartir quand la barrière s'ouvre, donc il faut `notifyAll()`.

**Étape 4 : ce qu'on observe sans barrière**
- Sans la barrière ① : un thread rapide déplace ses particules (phase 2) pendant que
  les autres lisent encore les positions (phase 1). Ils calculent donc avec des positions
  « à moitié mises à jour ».
- Sans la barrière ② : un thread rapide commence le pas suivant (lecture) pendant que
  les autres écrivent encore les positions du pas actuel.
- Dans les deux cas, `ecartMax ≠ 0` et la valeur **change d'une exécution à l'autre**
  (ex. : 0.77, 0.73, 0.59), car elle dépend de l'ordre dans lequel le système fait tourner
  les threads : c'est une **condition de concurrence**. Le programme ne plante pas, mais il est faux.

**Étape 6 : pourquoi `compteur++` n'est-il pas sûr ?**
`compteur++` se fait en 3 opérations : lire la valeur, ajouter 1, écrire la valeur.
Deux threads peuvent lire la même valeur (ex. 10), ajouter 1 chacun et écrire 11 tous les deux :
un ajout est perdu. Résultats obtenus sans verrou : 1 769 886, 2 346 356, 1 760 084 (au lieu de 4 000 000).
Avec le `ReentrantLock` de `Compteur`, un seul thread à la fois fait l'opération : 4 000 000 à chaque fois.

**Étape 7 : pourquoi l'accélération n'atteint pas exactement T ?**
- Création et démarrage des threads, attente aux barrières (200 rendez-vous) : du temps sans calcul.
- Les blocs ne finissent pas tous en même temps : les rapides attendent le plus lent.
- La partie 2 (déplacement) est petite et les threads se partagent la mémoire et le cache.
- La machine a d'autres programmes en cours, et un nombre limité de cœurs.

## Mesures (version étape 3, N = 2000, 100 pas, meilleur de 3)

| Threads | Temps (ms) | Accélération |
|---|---|---|
| 1 | 963,2 | 1,00 |
| 2 | 470,6 | 2,05 |
| 4 | 334,0 | 2,88 |

Avec 2 threads on gagne environ ×2. Avec 4 threads, seulement ×2,9 au lieu de ×4, pour les
raisons données ci-dessus. (Le ×2,05 avec 2 threads s'explique par le fait que la machine
virtuelle Java optimise le code au fil des exécutions : la mesure à 1 thread est un peu pénalisée.)
Les temps varient selon la machine : relancez `Main` pour obtenir vos propres valeurs.

## Vérifications

| Vérification | Résultat |
|---|---|
| `ecartMax` avec la référence (étapes 2, 3, 5, bonus) | 0.0 |
| Trois exécutions de suite (étape 3) | écart 0.0 et 830 rencontres à chaque fois |
| Sans barrière (étape 4) | écart ≠ 0, différent à chaque exécution |
| Compteur sans verrou | < 4 000 000 |
| Compteur avec verrou | exactement 4 000 000 |
| Fin du programme | tous les threads se terminent |
