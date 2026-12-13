# Projet EV3 : robot ramasseur de palets (projet CR7)

Le robot doit saisir des palets et les déposer dans l’en-but adverse pendant le temps imparti. La version utilisée en compétition est **CouleurOpti V25**.

## Lancer le robot

1. Dans Eclipse, configurez le projet en Java 7 avec [leJOS EV3](https://sourceforge.net/p/lejos/wiki/Developing%20with%20leJOS/). Importez les quatre fichiers de [src/fina/](src/fina/) en gardant le package fina.
2. Branchez la roue gauche sur **B**, la roue droite sur **C**, la pince sur **D**, le capteur tactile sur **S2** et le capteur à ultrasons sur **S4**.
3. Transférez le programme sur la brique EV3 et lancez **fina.CouleurOptiV25**.
4. En essai, placez le robot sur la ligne de droite, face à l’en-but adverse, pince fermée. Appuyez sur **Entrée** pour démarrer. Maintenez **Échap** pour demander l’arrêt.

## Structure du programme

- [CouleurOptiV25](src/fina/CouleurOptiV25.java) : point d’entrée. Initialise les moteurs et les capteurs, puis lance l’agent.
- [AgentCouleurOptiV25](src/fina/AgentCouleurOptiV25.java) : enchaîne la recherche, l’approche, la saisie et le dépôt des palets.
- [PerceptionCouleurOptiV25](src/fina/PerceptionCouleurOptiV25.java) : lit les capteurs, filtre les mesures ultrasonores et détecte le contact.
- [ActionneurCouleurOptiV25](src/fina/ActionneurCouleurOptiV25.java) : commande les roues et la pince, et estime la position et l’orientation du robot à partir de la rotation des roues.

## Limites observées en essai

L’essieu des roues est instable et peut faire dévier le robot. L’équipe a limité la vitesse pour réduire ces écarts. Les collisions avec les murs ou le robot adverse sont à éviter.

## Livrables

Échéances indiquées dans la section [Documents à rendre](https://pellierd.github.io/homepage/teaching/ai/project/#documents-a-rendre) du sujet.

- **Semaine 3** : [Cahier des charges](livrable/Cahier%20des%20charges%20Nathan%20JR%20-%20revise.odt)
- **Semaine 5** : [Plan de développement initial](livrable/Plan_de_developpement_Robot_EV3.pdf)
- **Semaine 11** : [Plan de tests de la V25](livrable/Plan_de_test_CouleurOptiV25.md) ([plan initial](livrable/Plan_de_tests_Robot_EV3.pdf))
- **Semaine 12** : [Code source de la V25](src/fina/) et [documentation interne (section 4 du rapport)](livrable/Rapport-court-EV3.pdf#page=2)
- **Semaine 12** : [Rapport final](livrable/Rapport-court-EV3.pdf)

Le tableau [Planning des projets](https://pellierd.github.io/homepage/teaching/ai/project/#planning-des-projets) place le plan de tests en semaine 10 et le code avec sa documentation en semaine 11. Les semaines ci-dessus suivent la liste détaillée des livrables.
