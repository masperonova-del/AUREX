# AUREX Android

Application Android Kotlin + Jetpack Compose. Identité visuelle : noir profond, bleu électrique et argent.

## État actuel

Prototype Android de démonstration : inscription/connexion distantes via Supabase Auth, compatibilité avec les anciens comptes locaux sur l'appareil, mode invité temporaire, profil, solde fictif, carte de test non valide, opérations simulées et historique local.

## Fondation backend Supabase

Le dossier `supabase/` contient le premier schéma SQL pour préparer une application connectée :

- `profiles` : profil lié à l'identifiant Auth Supabase.
- `demo_transactions` : historique de transactions strictement simulées.
- Row Level Security (RLS) activée sur les deux tables.
- Chaque utilisateur ne peut lire/modifier que son propre profil et consulter/créer ses propres opérations de démonstration.
- Les opérations de démonstration sont immuables depuis le client (aucune règle UPDATE/DELETE).

### Mise en place

1. Créer un projet Supabase.
2. Ouvrir **SQL Editor** dans le tableau de bord.
3. Copier puis exécuter le contenu de `supabase/schema.sql`.
4. Récupérer l'URL du projet et la clé **publishable** depuis le panneau Connect. Ne jamais utiliser ni intégrer une clé `service_role` dans l'application Android.
5. Communiquer uniquement l'URL du projet et la clé publishable si nécessaire pour configurer l'application. Ne jamais partager de mot de passe, code de connexion ou secret d'administration.

Le schéma SQL constitue une fondation de données séparée. La version 1.3 utilise Supabase Auth pour l'inscription, la connexion et la session distante ; les soldes, cartes et opérations restent des données de démonstration locales et ne sont pas synchronisés dans ces tables.

## Feuille de route

1. **Backend** — schéma PostgreSQL et isolation des données avec RLS (fondation ajoutée).
2. **Authentification distante** — inscription, connexion, déconnexion et session Supabase.
3. **Profil synchronisé** — mêmes informations sur plusieurs appareils.
4. **Historique synchronisé** — transactions fictives avec statuts et horodatages.
5. **Tests de sécurité** — vérifier qu'un compte ne peut jamais lire les données d'un autre.

## Limites et sécurité

AUREX est un prototype éducatif. Il ne détient pas de fonds, n'émet pas de carte Visa/Mastercard et n'effectue aucun paiement réel. Les soldes et transactions sont fictifs. Une intégration financière réelle exigerait notamment des prestataires autorisés, les validations réglementaires applicables, une architecture serveur dédiée et des audits de sécurité. Ne pas saisir de vraies coordonnées bancaires ni de secrets dans le prototype.

## Compilation

Projet Android Kotlin avec JDK 17 et Android SDK 35. Le workflow GitHub Actions compile l'APK de débogage.


## Accès invité temporaire — branche 1.2

La branche de travail `feature/guest-wallet-premium-v1-2` ajoute un parcours de découverte sans téléphone ni adresse e-mail :

- durée au choix : 1 heure, 24 heures, 7 jours ou 30 jours ;
- identifiant invité généré localement ;
- date d'expiration visible dans l'application ;
- fermeture automatique de la session et suppression des données de démonstration à échéance ;
- aucun compte bancaire, argent réel, carte de paiement ou transfert.

Le parcours invité est conçu pour tester l'interface, pas pour ouvrir un compte financier sans vérification. Les comptes de démonstration ne permettent aucun paiement réel.

## Positionnement de lancement

AUREX reste pour le moment un prototype éducatif. Le lancement public ne doit pas annoncer de paiements, de carte émise, de dépôt, de retrait ou de solde réel tant qu'un partenaire agréé, les autorisations applicables, les contrôles de sécurité et les tests de conformité ne sont pas en place.


## Configuration Supabase (AUREX 1.3)

L'authentification distante utilise Supabase Auth avec une clé publishable. Configure ces deux valeurs localement dans `~/.gradle/gradle.properties` ou dans l'environnement du runner CI :

```properties
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_...
```

Le workflow GitHub exige les secrets `SUPABASE_URL` et `SUPABASE_PUBLISHABLE_KEY` et échoue si l'un manque. L'URL et la clé publishable sont intégrées au BuildConfig au moment de la compilation. Ne jamais utiliser une clé `service_role` ou une clé secrète dans l'application Android. Le callback Android `aurex://auth/callback` doit également être autorisé dans les URL de redirection de Supabase Auth.

Les nouveaux comptes utilisent Supabase Auth (e-mail + mot de passe). Les anciens comptes locaux restent accessibles via l'option dédiée sur l'appareil où ils ont été créés. Le mode invité reste local et temporaire. Le profil distant synchronise actuellement le nom et le téléphone ; l'adresse e-mail du compte distant est affichée en lecture seule, car son changement exige un parcours de confirmation distinct. Le portefeuille, les soldes et les opérations restent fictifs.
