# Publier « Livre de recettes » sur Google Play

## Étape 1 — Compte développeur
- Créez un compte sur la **Google Play Console** : https://play.google.com/console (frais d'inscription unique de 25 $).
- Choisissez un compte **personnel** (ou « organisation » si vous avez une entreprise avec un numéro D-U-N-S).
- Google vérifie votre identité ; cela peut prendre quelques jours.

## Étape 2 — Créer l'application
Dans la Play Console : **Créer une application** → nom « Livre de recettes », langue par défaut Français, type **Application**, **Gratuite**.

## Étape 3 — Fiche Play Store (textes et images)

**Nom** (30 caractères max) :
> Livre de recettes

**Description courte** (80 caractères max) :
> Votre carnet de cuisine et de pâtisserie : écrivez, ajustez et cuisinez.

**Description complète** :
> Livre de recettes est votre carnet de cuisine personnel, élégant et simple.
>
> Deux parties, Cuisine et Pâtisserie, pour ranger toutes vos recettes : entrées, plats, sauces, gâteaux, tartes, biscuits…
>
> • Écrivez vos recettes sur des pages claires : temps de préparation et de cuisson, parts, ingrédients avec leur quantité, étapes et notes.
> • Changez le nombre de parts : toutes les quantités sont recalculées automatiquement.
> • Cochez les ingrédients au fur et à mesure de vos courses ou de la préparation.
> • Notez vos recettes avec des étoiles et indiquez leur difficulté.
> • Mode « Cuisiner pas à pas » : une étape à la fois en grand, l'écran reste allumé, et un minuteur se lance d'un geste.
> • Trouvez une recette sur internet et importez-la en un partage depuis votre navigateur.
> • Partagez une recette par SMS, WhatsApp ou e-mail.
> • Favorites, catégories et recherche par nom ou par ingrédient.
>
> Vos recettes restent sur votre téléphone : pas de compte, pas de publicité.

**Images fournies dans ce dossier** :
- `icone-512.png` → Icône de l'application (512 × 512).
- `banniere-1024x500.png` → Image de présentation (1024 × 500).

**Captures d'écran** (au moins 2, obligatoires) : lancez l'application sur votre téléphone, ajoutez 2 ou 3 belles recettes, puis faites des captures (bouton marche + volume bas) de la liste, d'une recette et du mode cuisine.

**Catégorie** : Cuisine et boissons (« Food & Drink »).

## Étape 4 — Contenu de l'application (questionnaires)
- **Politique de confidentialité** : publiez le fichier `politique-confidentialite.html` en ligne (par exemple gratuitement avec Google Sites ou GitHub Pages) et collez son adresse. Remplacez d'abord l'adresse e-mail de contact dans le fichier.
- **Sécurité des données** : « L'application ne collecte ni ne partage aucune donnée utilisateur ». Les recettes restent sur l'appareil.
- **Publicités** : Non.
- **Accès à l'application** : tout est accessible sans identifiant.
- **Classification du contenu** : remplissez le questionnaire (catégorie Utilitaire / autre ; aucune violence, etc.) → classification « Tout public ».
- **Public cible** : 13 ans et plus (ou 18+), pour éviter les obligations liées aux enfants.

## Étape 5 — Test fermé (obligatoire pour un nouveau compte personnel)
Google exige, pour les comptes personnels récents, un **test fermé avec au moins 12 testeurs inscrits pendant 14 jours d'affilée** avant de pouvoir publier pour tout le monde.

1. **Tester → Test fermé → Créer une version** : envoyez le fichier `livre-de-recettes.aab` (lien « recettes-play » du LISEZ-MOI, compilé et signé par GitHub).
2. Ajoutez une liste de testeurs (adresses Gmail de 12 à 20 proches, pour garder de la marge si certains se désinscrivent).
3. Envoyez-leur le lien d'inscription : ils doivent l'accepter puis installer l'application **depuis Google Play** et la garder installée 14 jours, en l'ouvrant de temps en temps.
4. Recueillez leurs remarques ; vous pouvez envoyer des versions corrigées pendant le test (pensez à augmenter `versionCode`).

## Étape 6 — Production
Après les 14 jours : **Tableau de bord → Demander l'accès à la production**, répondez aux questions sur le test, puis créez une version en **Production** avec le dernier `.aab`. L'examen par Google prend en général de quelques heures à quelques jours.

## Mises à jour
Modifiez le code, augmentez `versionCode` et `versionName` dans `app/build.gradle.kts` : GitHub recompile et signe le nouveau `.aab`, à envoyer dans une nouvelle version.
