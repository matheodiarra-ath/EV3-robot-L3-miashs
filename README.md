# EV3-robot-L3-miashs
Creaction d un robot ramasseur de palais 


nous avons plusieurs classes dans notre programme 

# Projet EV3 : robot ramasseur de palets

## 1. Objectif du projet
- Objectif : l'objectif du projet mettre le plus de palais possible dans le but adverse dans le temps imparti.
- Version de référence : …

## 2. Lancer le robot
- Outils nécessaires : …
- Branchement des moteurs et des capteurs : notre programme est calibré tel que: 
- Classe à lancer et transfert sur l’EV3 : classe à lancer: CouleurOptiV2_2
Attention,  les classes:
- AgentCouleurOptiV2_2,
- PerceptionCouleurOptiV2_2,
- ActionneurCouleurOptiV2_2 doivent également être importées !
- Position de départ : Ligne de droite
- Commandes de démarrage et d’arrêt :

## 3. Structure du programme
## Structure du programme CouleurOpti V2.2

- `CouleurOptiV2_2` : point d’entrée (`main`). Initialise les moteurs et les capteurs, instancie les autres classes et lance le programme.
  
- `AgentCouleurOptiV2_2` : pilote la stratégie du robot. Enchaîne la recherche, l’approche et la saisie des palets, puis le dépôt dans l’en-but adverse et le recalage.
  
- `PerceptionCouleurOptiV2_2` : lit les capteurs ultrason et tactile. Filtre les échos pour repérer les palets et signale le contact lors de la saisie.
  
- `ActionneurCouleurOptiV2_2` : commande les roues et la pince. Met à jour la position et l’orientation du robot à partir de la rotation des roues.

## 4. Fonctionnement du robot
- Premier palet : …
- Recherche, prise et dépôt des palets suivants : …
- Limites observées en essai : …

## 5. Livrables
- Cahier des charges : …
- Plan de développement : …
- Plan de tests : …
- Rapport final : …
