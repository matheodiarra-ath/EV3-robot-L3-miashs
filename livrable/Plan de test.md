# Robot ramasseur de palets – CouleurOptiV25 (LEGO EV3, leJOS)

L3 MIASHS, Université Grenoble Alpes – projet de robotique encadré par M. Damien Pellier  
Équipe : Nathan OUBLIÉ, Mathéo DIARRA, Ethan BERCIER (et Killian NAVARRO TOUCHANE, qui a quitté le projet en cours de route)  
Décembre 2026

## Sommaire

1. [Introduction](#1-introduction)
   - [1.1 Objectifs et méthodes](#11-objectifs-et-méthodes)
   - [1.2 Documents de référence](#12-documents-de-référence)
   - [1.3 Liste des tests](#13-liste-des-tests)
2. [Guide de lecture](#2-guide-de-lecture)
3. [Concepts de base](#3-concepts-de-base)
4. [Tests fonctionnels](#4-tests-fonctionnels)
5. [Tests d'intégration](#5-tests-dintégration)
6. [Tests unitaires](#6-tests-unitaires)
7. [Vérification de la documentation](#7-vérification-de-la-documentation)
8. [Annexes](#8-annexes)
9. [Glossaire](#9-glossaire)
10. [Références](#10-références)
11. [Index](#11-index)

## 1. Introduction

Ce document présente les tests que nous avons faits sur notre robot. Le programme testé est **CouleurOptiV25**, celui que nous avons utilisé en qualification et en compétition. Pour chaque test, nous indiquons ce qu'il vérifie, comment le refaire, quand il est réussi et ce que nous avons obtenu.

Les tests suivent l'ordre du modèle vu en cours (fonctionnels, intégration, unitaires), mais nous les avons passés dans l'autre sens : avant de lancer un match, il fallait déjà que le robot sache avancer d'un mètre en ligne droite.

### 1.1 Objectifs et méthodes

Le plus long n'a pas été d'écrire la stratégie, mais d'obtenir un robot qui fait vraiment ce qu'on lui demande. Nous avons donc suivi une règle simple : **chaque valeur du programme vient d'une mesure faite sur le vrai robot, sur le vrai terrain.** Pour chaque réglage :

1. on fait faire au robot un seul mouvement ou une seule mesure ;
2. on recommence plusieurs fois en mesurant au mètre ruban ;
3. on corrige la constante dans le code jusqu'à obtenir plusieurs fois de suite le bon résultat ;
4. on relance un match complet pour vérifier que rien d'autre n'est cassé.

Tous les tests ont été faits avec une batterie bien chargée et sur le même terrain, car le robot ne se comporte pas pareil avec une batterie à moitié vide.

### 1.2 Documents de référence

- le règlement de la compétition et les consignes du projet ;
- le code de CouleurOptiV25 : `CouleurOptiV25.java`, `ActionneurCouleurOptiV25.java`, `PerceptionCouleurOptiV25.java` et `AgentCouleurOptiV25.java`.

### 1.3 Liste des tests

Tous nos tests, dans l'ordre où nous les avons passés. Le détail de chacun se trouve dans les parties 4 à 6.

| Ordre | Test | Niveau | Ce qu'on vérifie | Résultat |
| :---: | --- | --- | --- | --- |
| 1 | TU-01 Branchements | unitaire | moteurs et capteurs sur les bons ports | conforme |
| 2 | TU-02 Pince | unitaire | angle d'ouverture, palet bien tenu | 900° |
| 3 | TU-03 Bouton de la pince | unitaire | le palet est détecté au fond de la pince | validé |
| 4 | TU-04 Avancer de 1 m | unitaire | diamètre des roues | 5,49 cm |
| 5 | TU-05 Rotation de 4 tours | unitaire | le robot tourne bien de l'angle demandé | moins de 5° d'erreur sur 4 tours |
| 6 | TU-06 Mesures de l'ultrason | unitaire | distance lue, zone aveugle | +8 cm ; palet invisible sous 20 cm |
| 7 | TU-07 Correction du scan | unitaire | le robot vise le centre du palet | −13° |
| 8 | TI-01 Aller-retour | intégration | position calculée = position réelle | moins de 3 cm d'écart |
| 9 | TI-02 Scan | intégration | le scan trouve le bon palet | validé |
| 10 | TI-03 Visée fine et approche | intégration | palet pris, obstacle refusé | validé |
| 11 | TI-04 Dépôt et recalages | intégration | palet dans l'en-but, position corrigée | validé |
| 12 | TF-01 Premier palet | fonctionnel | premier but le plus tôt possible | validé |
| 13 | TF-02 Qualifications | fonctionnel | robot seul, un maximum de palets | 4 palets en moyenne |
| 14 | TF-03 Compétition finale | fonctionnel | conditions réelles face aux autres robots | compétition gagnée |

## 2. Guide de lecture

**Maîtrise d'œuvre.** Pour reprendre le robot, il faut passer les tests unitaires (partie 6) dans l'ordre, puis les parties 5 et 4. Chaque test indique la fonction concernée.

**Maîtrise d'ouvrage.** La partie 4 relie le règlement à nos tests, et le tableau 1.3 donne le bilan.

## 3. Concepts de base

**Les quatre classes.** `CouleurOptiV25` crée les moteurs et capteurs, attend ENTRÉE et lance l'agent. `ActionneurCouleurOptiV25` fait bouger les roues et la pince et calcule la position. `PerceptionCouleurOptiV25` lit l'ultrason et le bouton et analyse les scans. `AgentCouleurOptiV25` contient la stratégie.

**Repère.** L'origine est le point de départ ; x va vers l'en-but adverse, y vers la gauche. Palets en x = 60, 120, 180 et y = 0, 50, 100. Ligne de l'en-but à x = 240, mur du fond à x = 270. Avant chaque manche, on règle `Y_DEPART` (0, 50 ou 100).

**Odométrie.** Le robot calcule sa position à partir des tours de roue, avec deux constantes : le diamètre des roues `DIAM` et l'écart entre les roues `ECART`.

**Scan.** Le robot tourne lentement (80 °/s) et garde une mesure de l'ultrason par degré. Un palet est un objet de 4° à 45° de large, au moins 10 cm devant ce qu'il y a de chaque côté.

**Retard de l'ultrason.** Le capteur donne sa mesure environ 355 ms trop tard, ce qui décale la direction du palet pendant un scan.

**Couloir et recalage.** Pour déposer, le robot passe entre deux lignes de palets (y = 25 ou 75). Après chaque dépôt, il mesure sa distance aux murs pour corriger sa position.

## 4. Tests fonctionnels

Ces tests portent sur le robot complet, sur le terrain, une fois les parties 5 et 6 validées.

| Exigence du règlement | Test |
| --- | --- |
| Marquer en premier pour le bonus de 3 points (art. 4.4.4) | TF-01 |
| Marquer le plus de palets saisis puis déposés, sans les pousser (art. 4.4.4) | TF-02 |
| Jouer en autonomie face aux autres robots (art. 4.3, 4.4.5 et 6) | TF-03 |

### TF-01 – Premier palet

Le premier palet est toujours 60 cm devant le robot, donc on ne le cherche pas : le robot ouvre la pince en roulant, va tout droit jusqu'au bouton, puis rejoint un couloir par une diagonale de 30° sur 50 cm et file au mur du fond (`premierPalet`). Nous l'avons testé trois fois depuis chaque départ, avec les 9 palets en place : le palet est déposé à chaque fois sans toucher les autres. Nous avons fait le choix de ne pas aller plus vite sur ce trajet : nous savions que nous n'aurions sûrement pas les 3 points du premier but, mais en roulant plus vite le robot perdait trop son odométrie et toute la suite du match était faussée. Nous avons préféré un robot qui tient dans la durée.

### TF-02 – Qualifications

Robot seul, 9 palets en place : on lance des manches complètes depuis les trois départs et on compte les palets marqués (`jouer`). En bonnes conditions, le robot a pris 4 palets en moyenne par manche. Ces essais nous ont aussi montré qu'après un dépôt le robot faisait presque un tour complet avant de scanner ; le scan commence maintenant du côté des palets.

### TF-03 – Compétition finale

Test en conditions réelles, face aux autres équipes, sans toucher au robot pendant les manches. Avant chaque manche, nous vérifiions la batterie, la pince fermée et le départ choisi. **Nous avons gagné la compétition** avec CouleurOptiV25.

**Limites.** Avant la compétition, nous n'avons testé le robot adverse qu'avec des obstacles immobiles. Le code gère pourtant ce cas : demi-tour si l'obstacle est encore vu à 15 cm (TI-03), changement de couloir si le robot est bloqué avant le mur (3 essais).

## 5. Tests d'intégration

| Ce qu'on vérifie | Classes concernées | Test |
| --- | --- | --- |
| Les déplacements mettent bien à jour la position | Actionneur | TI-01 |
| Le scan trouve le bon palet | Perception et Actionneur | TI-02 |
| Le robot attrape un palet et refuse un obstacle | Agent, Perception, Actionneur | TI-03 |
| Le dépôt et les recalages se passent bien | Agent, Perception, Actionneur | TI-04 |

### TI-01 – Aller-retour

Le robot avance de 1 m, fait demi-tour, revient et refait demi-tour, en partant d'un scotch au sol. Il revient à moins de 3 cm de son point de départ, dans le bon sens : les déplacements (`avancer`, `tourner`) et le calcul de la position (`bouger`, `angleFait`) sont cohérents avec la réalité.

### TI-02 – Scan

On pose un palet à 50 cm, dans l'axe puis décalé, avec le mur derrière, et on lance un scan dans les deux sens (`scan`, `demiScan`, `chercherPalet`). Le robot vise bien le palet le plus proche et ne prend jamais le mur pour un palet, car il est beaucoup plus large que 45°. Un endroit raté deux fois est ensuite ignoré (`dejaRate`).

### TI-03 – Visée fine et approche

Le robot se place à 40 cm du palet, vise avec un petit balayage aller-retour, avance à 200 °/s, s'arrête à 15 cm pour vérifier, puis finit jusqu'au bouton (`affiner`, `approche`). Avec un palet, il le prend presque à chaque fois ; avec une boîte haute à la place, il la voit encore à 15 cm et fait demi-tour. Une approche plus rapide ratait plus de palets, car le robot ne rattrapait plus ses petites erreurs de visée.

### TI-04 – Dépôt et recalages

Avec un palet dans la pince et une position volontairement faussée, le robot rejoint un couloir, s'arrête à 20 cm du mur du fond, se recale dessus, lâche le palet dans l'en-but puis se recale sur le mur latéral (`deposer`, `lacherAuMur`, `recalerSurMur`, `recalerY`). Le palet est bien déposé et la position est corrigée à quelques centimètres près. Sans ces recalages, les petites erreurs de virage s'additionnaient et le robot visait à côté des palets au bout de deux minutes.

## 6. Tests unitaires

### TU-01 – Branchements

On fait tourner chaque moteur et on lit chaque capteur pour vérifier les ports utilisés dans `CouleurOptiV25` : roue gauche B, roue droite C, pince D, bouton S2, ultrason S4. Tout est conforme.

### TU-02 – Pince

Pince fermée au départ (sa position de départ sert de zéro), on l'ouvre jusqu'à laisser passer un palet, puis on enchaîne plusieurs ouvertures et fermetures avec un palet. L'angle retenu est de **900°** : la pince s'ouvre toujours de la même façon et tient bien le palet.

### TU-03 – Bouton de la pince

On appuie à la main sur le bouton, puis on pousse des palets dans la pince : `touche` les détecte à chaque fois et le robot s'arrête bien au contact.

### TU-04 – Avancer de 1 m

On demande 100 cm et on mesure la distance réelle. Avec la valeur théorique de 5,6 cm, le robot ne faisait que 98 cm ; nous avons donc retenu **DIAM = 5,49 cm** (5,6 × 98 / 100). Nous avons voulu rembourrer les roues, mais cela changeait toutes nos mesures : nous ne l’avons donc pas fait.

### TU-05 – Rotation de 4 tours

Le robot fait 4 tours sur place vers la gauche, puis vers la droite, et on regarde s'il revient dans sa direction de départ ; 4 tours rendent visible une erreur qui passerait inaperçue sur un seul. Avec `ECART = 12.17`, l'erreur reste sous 5° dans les deux sens. Avant ce test, nous corrigions chaque virage à la main (96,7° pour un quart de tour), ce qui ne marchait qu'un jour sur deux.

### TU-06 – Mesures de l'ultrason

On compare la distance lue à la distance réelle pour un palet (10 à 70 cm), le mur et un robot. Le palet est mesuré environ **8 cm trop loin**, et il n'est plus vu sous **20 cm environ** (il ne fait que 4 cm de haut), alors qu'un mur ou un robot restent visibles. C'est ce qui permet à l'approche de reconnaître un obstacle.

### TU-07 – Correction du scan

Avec un palet seul à 50 cm, on lance des scans à 80 °/s en changeant la correction d'un degré à chaque fois. Sans correction, le robot visait 10 cm trop à droite ; la bonne valeur était **−13°**. Ce décalage vient du retard de l'ultrason (environ 355 ms, fixé dans `RETARD_ULTRASON_MS`), d'où la correction calculée de −12,8° dans le code. Pour qu'une valeur extrême ne fausse pas la direction, les mesures du scan sont lissées par une **médiane sur 7°** (`lisser`).

## 7. Vérification de la documentation

Nous avons comparé les procédures décrites dans les commentaires avec leur implémentation dans la V25.

- `CouleurOptiV25` : comme indiqué dans le commentaire de lancement, `main()` attend un appui sur Entrée avant d’appeler `agent.jouer()`.
- `AgentCouleurOptiV25` : `premierPalet()` exécute la diagonale annoncée : le robot tourne de 30°, avance de 50 cm, puis revient au cap 0. Le sens du virage dépend de la ligne de départ.
- `PerceptionCouleurOptiV25` : `lisser()` applique une médiane sur sept mesures au maximum, avec une fenêtre plus courte aux extrémités du scan, comme indiqué dans le commentaire.
- `ActionneurCouleurOptiV25` : `avancer()` utilise les rotations relevées sur les deux roues pour estimer la distance parcourue, puis `bouger()` met à jour la position du robot.

Nous avons également contrôlé les constantes et les unités :

- les valeurs mesurées sont bien celles du code : `DIAM` = 5,49, `ECART` = 12,17, `PINCE` = 900, `RETARD_ULTRASON_MS` = 355, `OFFSET_US` = 8, `VITESSE_SCAN` = 80 ;
- les unités sont indiquées en commentaire. Attention : l'ultrason travaille en mètres (seuils de 0,20 et 0,30) et les déplacements en centimètres.

**Écart relevé.** Le commentaire de lancement indique que la pince se ferme seulement après la vérification à l’ultrason et le contact. Dans le code, la pince peut aussi se fermer après une approche ratée. C’est la validation de la prise, et non la fermeture de la pince, qui dépend de ces deux conditions. Le commentaire reste à corriger.

## 8. Annexes

### Annexe A – Valeurs retenues dans le code

| Constante | Classe | Valeur | Test |
| --- | --- | --- | --- |
| `DIAM` | Actionneur | 5,49 cm | TU-04 |
| `ECART` | Actionneur | 12,17 cm | TU-05 |
| `PINCE`, `SENS` | Actionneur | 900°, 1 | TU-02 |
| `OFFSET_US` | Perception | 8 cm | TU-06 |
| `RETARD_ULTRASON_MS` | Perception | 355 ms | TU-07 |
| `CORRECTION` | Perception | −12,8° (calculée) | TU-07 |
| `VITESSE_SCAN` | Perception | 80 °/s | TU-07 |
| `DIST_VERIF`, `SEUIL_OBSTACLE` | Agent | 15 cm, 0,30 m | TI-03 |
| `SEUIL_MUR` | Agent | 0,20 m | TI-04 |

## 9. Glossaire

- **Cap** : direction du robot en degrés (0 = vers l'en-but adverse).
- **Couloir** : bande y = 25 ou y = 75, entre deux lignes de palets.
- **En-but** : zone de 30 cm derrière la ligne blanche, au fond du terrain.
- **leJOS** : environnement pour programmer la brique EV3 en Java.
- **Médiane** : valeur du milieu quand on range les mesures dans l'ordre ; une mesure extrême ne la change pas.
- **Odométrie** : calcul de la position à partir des tours de roue.
- **Recalage** : correction de la position grâce à la distance aux murs.
- **Scan** : rotation lente avec une mesure de l'ultrason par degré.

## 10. Références

- Règlement de la compétition et consignes du projet de robotique, L3 MIASHS.
- Modèle de plan de test fourni par l'enseignant.
- Documentation de leJOS EV3.

## 11. Index

| Mot-clé | Où le trouver |
| --- | --- |
| Compétition | TF-03 |
| Correction du scan | 3, TI-02, TU-07 |
| Couloir | 3, TF-01, TI-04 |
| Médiane | TI-03, TU-07 |
| Odométrie | 3, TI-01 |
| Pince | TU-02, TI-03 |
| Premier but | TF-01 |
| Qualifications | TF-02 |
| Recalage | 3, TI-04 |
| Retard de l'ultrason | 3, TI-02, TU-07 |
