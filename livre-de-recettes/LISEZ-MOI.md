# Livre de recettes — application Android

Carnet de recettes en deux parties, **Cuisine** et **Pâtisserie** :

- pages à remplir : nom, temps de préparation et de cuisson, parts, ingrédients (quantité + ingrédient), étapes, notes ;
- liste d'ingrédients à cocher, quantités recalculées automatiquement selon le nombre de parts ;
- évaluation (étoiles), difficulté, favorites, recherche, catégories ;
- mode « Cuisiner pas à pas » plein écran, avec minuteur quand une étape indique une durée (« 20 min ») ;
- partage d'une recette (SMS, WhatsApp, mail…) ;
- import d'une recette trouvée sur internet : sur la page du site, touchez **Partager → Livre de recettes**, ou collez le lien dans l'application. Les sites de cuisine courants (Marmiton, 750g, Cuisine AZ, Journal des Femmes…) sont lus automatiquement.

Les recettes sont gardées sur le téléphone, sans compte ni serveur.

Technique : Kotlin, Jetpack Compose (Material 3), Android 8.0 minimum (API 26), cible Android 16 (API 36) comme l'exige Google Play.

---

## Compilation automatique (GitHub), comme pour les mots fléchés

Ce dossier est dans le même dépôt GitHub que les mots fléchés. À chaque modification, GitHub compile l'application (onglet **Actions**, « Livre de recettes ») :

- **APK de test** (à installer directement sur le téléphone) :
  https://github.com/nicolasmasini-wq/Mots-fl-ch-s-/releases/download/recettes-test/livre-de-recettes.apk
- **Fichier pour Google Play** (AAB signé avec la même clé d'upload que les mots fléchés) :
  https://github.com/nicolasmasini-wq/Mots-fl-ch-s-/releases/download/recettes-play/livre-de-recettes.aab

Ces deux liens se mettent à jour à chaque modification fusionnée dans la branche `main`. Pour une nouvelle version sur Google Play, augmenter `versionCode` et `versionName` dans `app/build.gradle.kts`.

## Avec Android Studio (facultatif)

### Ouvrir le projet

1. Installez **Android Studio** (gratuit) : https://developer.android.com/studio
2. Dans Android Studio : **File → Open** et choisissez le dossier `livre-de-recettes`.
3. Attendez la fin de la synchronisation Gradle (barre en bas ; la première fois, quelques minutes).
   Si Android Studio propose de mettre à jour le « Android Gradle Plugin », vous pouvez accepter.

### Essayer sur votre téléphone

1. Sur le téléphone : **Paramètres → À propos du téléphone**, touchez 7 fois « Numéro de build » pour activer le mode développeur, puis dans **Options pour les développeurs**, activez **Débogage USB**.
2. Branchez le téléphone en USB, acceptez l'autorisation qui s'affiche.
3. Dans Android Studio, choisissez votre téléphone en haut, puis cliquez sur ▶ **Run**.

### Avant de publier

- **Identifiant de l'application** : `fr.nicolas.livrerecettes` (dans `app/build.gradle.kts`, ligne `applicationId`). Il doit être unique sur Google Play et **ne pourra plus changer** après la première publication. Changez-le maintenant si vous le souhaitez (lettres minuscules, points, ex. `fr.monnom.livrerecettes`).
- **Version** : à chaque nouvelle mise à jour envoyée sur Google Play, augmentez `versionCode` (1, 2, 3…) et `versionName` (« 1.0 », « 1.1 »…).

### Fabriquer le fichier pour Google Play (.aab signé)

1. **Build → Generate Signed App Bundle or APK… → Android App Bundle**.
2. **Create new…** pour créer votre clé de signature (fichier `.jks`).
   ⚠️ Gardez précieusement ce fichier et ses mots de passe (copie sur une clé USB ou un cloud) : sans eux, impossible de mettre l'application à jour.
3. Choisissez **release**, puis **Create**. Le fichier `app-release.aab` se trouve dans `app/release/`.

### Publier sur Google Play

Voir le fichier `google-play/PUBLIER-SUR-GOOGLE-PLAY.md` : compte développeur, fiche de l'application (textes, icône, bannière, captures), politique de confidentialité, test fermé obligatoire, puis mise en production.
