# Mots fléchés — application Android

Application Android (Kotlin + Jetpack Compose) de mots fléchés, **hors ligne d'abord** :
on joue toujours depuis la base locale, et le réseau sert seulement à récupérer de nouvelles grilles.

## Ouvrir le projet

1. Ouvrir ce dossier dans Android Studio (version récente).
2. Laisser Gradle se synchroniser (Android Studio proposera peut-être de mettre à jour les versions : accepter).
3. Lancer la configuration `app` sur un émulateur ou un téléphone.

Tester la logique du jeu (sans Android) : `./gradlew :core:test`

## Architecture

```
core/   Kotlin pur, testé : modèle de grille, lecture du JSON, règles du jeu
app/    Android : écrans Compose, base Room, synchro WorkManager
```

- **Hors ligne** : les grilles de `app/src/main/assets/puzzles/` sont copiées dans la base Room
  au premier lancement. La progression est sauvegardée automatiquement en base à chaque lettre.
- **En ligne** : `SyncWorker` (WorkManager) tourne au démarrage puis une fois par jour, seulement
  quand une connexion est disponible. Il lit `<serveur>/index.json` et télécharge les grilles absentes.
  Le serveur est de simples fichiers statiques. Adresse à régler dans `app/build.gradle.kts`
  (`PUZZLE_SERVER_URL`, vide = 100 % hors ligne).

## Format d'une grille

```json
{
  "id": "demo-001", "title": "Pour commencer", "difficulty": 1,
  "grid": ["#####", "#SOLE", "#ETES", "#LEST"],
  "clues": [
    { "row": 0, "col": 1, "dir": "DOWN",   "text": "Assaisonne les plats" },
    { "row": 1, "col": 0, "dir": "ACROSS", "text": "Poisson plat" }
  ]
}
```

- `#` = case de définition (une case peut porter deux définitions).
- Le mot commence à la case voisine dans son sens. Pour une flèche coudée, ajouter `startRow`/`startCol`.
- Le mot s'arrête à la prochaine case `#` ou au bord. Les lettres sont sans accents.
- Le parseur refuse une grille dont une lettre n'appartient à aucun mot.

## Générateur de grilles aléatoires

Le bouton « Nouvelle grille » génère une grille sur le téléphone, sans réseau
(`core/.../PuzzleGenerator.kt`) :

1. tirage d'un motif : première ligne et première colonne en cases de définitions, puis des cases
   de définitions placées au hasard, sans mot trop long ni lettre orpheline ;
2. remplissage par retour arrière (backtracking) avec le dictionnaire, en commençant toujours par
   l'emplacement qui a le moins de mots possibles ; chaque mot n'apparaît qu'une fois ;
3. en cas d'échec, nouveau motif.

| Niveau | Taille | Mots autorisés | Mots de 2 lettres |
|---|---|---|---|
| 1 Facile | 7 × 8 | niveau 1 (très courants), 6 lettres max | ≤ 30 % |
| 2 Moyen | 8 × 10 | niveaux 1–2, 6 lettres max | ≤ 25 % |
| 3 Difficile | 9 × 11 | niveaux 1–3, 7 lettres max | ≤ 22 % |
| 4 Expert | 10 × 12 | niveaux 1–4, 7 lettres max ; mots rares en priorité | ≤ 22 % |

Le dictionnaire est `core/src/main/resources/fr/motsfleches/core/dictionnaire.tsv`
(une ligne par mot : `MOT<TAB>niveau<TAB>définition 1|définition 2`, accents permis).
Il contient environ 4 000 mots (≈ 7 100 en comptant les thèmes et les définitions difficiles). Plus il est riche, plus les grilles sont variées.

## Thèmes

« Nouvelle grille » propose un niveau puis un thème : 🎬 Cinéma, ⚽ Sport, 🌍 Géographie, 🍳 Cuisine,
🎓 Culture générale, 🐾 Animaux, 🎒 Ados, 🎵 Musique, 🇫🇷 France et régions, 🌿 Nature, ou 🎲 Sans thème. Les mots du thème (fichier
`core/src/main/resources/fr/motsfleches/core/themes.tsv`, environ 350 à 700 par thème) sont placés en
priorité avec une définition propre au thème, et le mot mystère est pris dans le thème. Le reste de la
grille est complété avec le dictionnaire général.

## Mot mystère, chrono et score

- Chaque grille générée cache un **mot mystère** : ses lettres sont numérotées dans la grille
  et apparaissent en haut de l'écran au fur et à mesure qu'on les trouve.
- **Compte à rebours** : temps cible de 4, 7, 10 ou 14 minutes selon le niveau ; ensuite le chrono continue.
- **Score** (`core/.../Scoring.kt`) : 1 000 × niveau, + 2 × niveau par seconde d'avance, − 100 par lettre révélée.
- **Sanction du retard** : − 2 × niveau par seconde de dépassement (plancher 100 × niveau), note limitée à 2 étoiles.
- **Lettre fausse** : la case passe au rouge pendant 2 secondes.
- **Réglages** (⚙) : couleur des cases (5 choix), mode nuit (système / clair / sombre), son on/off.
- **Étoiles** : 3 sans aide et dans le temps, 2 avec au plus 2 aides ou dans 1,5 × le temps, 1 sinon.
- **Records** : les 10 meilleurs scores par niveau, gardés sur le téléphone. Le classement mondial
  passera par Google Play Jeux au moment de la publication.

## Niveaux de difficulté

Chaque grille porte un champ `difficulty` de 1 à 4 (1 Facile, 2 Moyen, 3 Difficile, 4 Expert) ;
le parseur refuse toute autre valeur. L'écran d'accueil propose un filtre « Tous / 1 / 2 / 3 / 4 ».
La grille d'exemple est de niveau 1 : il faudra des grilles des niveaux 2 à 4.

## Jouer

Toucher une case la sélectionne, la toucher à nouveau change de sens. Toucher une définition
sélectionne son mot. Clavier AZERTY intégré, boutons « Vérifier » et « Révéler la lettre ».

## Grille du jour, codes de partage et badges

- **Grille du jour** (`core/Daily.kt`) : calculée hors ligne à partir de la date, donc la même pour tout le
  monde ; niveau Moyen, thème qui tourne chaque jour. La série (`Streak`) compte les jours réussis d'affilée.
- **Code de partage** (`core/PuzzleCode.kt`) : « 21-K7Q2M9 » = niveau 2, thème 1 (Cinéma), graine du générateur.
  Le même code redonne la même grille sur un téléphone qui a la même version de l'appli.
- **Badges** (`core/Badges.kt`) : calculés à partir des scores enregistrés, rien d'autre à stocker.
- **Tutoriel** au premier lancement, à revoir depuis les réglages.
