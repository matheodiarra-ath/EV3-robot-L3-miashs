# EV3-robot-L3-miashs
Creaction d un robot ramasseur de palais 


nous avons plusieurs classes dans notre programme 
## Structure du programme CouleurOpti V2.2

- `CouleurOptiV2_2` : point d’entrée (`main`). Initialise les moteurs et les capteurs, instancie les autres classes et lance le programme.
- 
- `AgentCouleurOptiV2_2` : pilote la stratégie du robot. Enchaîne la recherche, l’approche et la saisie des palets, puis le dépôt dans l’en-but adverse et le recalage.
- 
- `PerceptionCouleurOptiV2_2` : lit les capteurs ultrason et tactile. Filtre les échos pour repérer les palets et signale le contact lors de la saisie.
- 
- `ActionneurCouleurOptiV2_2` : commande les roues et la pince. Met à jour la position et l’orientation du robot à partir de la rotation des roues.
