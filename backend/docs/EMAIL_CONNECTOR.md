# Connecteur email — mise en service

Ce document explique comment brancher la plateforme ATS sur une boîte email
de captation. Il couvre à la fois la création du compte Gmail de test et
la configuration côté serveur.

---

## 1. Créer la boîte de captation Gmail

**Adresse retenue pour la démonstration** : `acs.ats@gmail.com`

Étapes :

1. Se rendre sur <https://accounts.google.com/signup>.
2. Créer un compte personnel classique avec le nom d'utilisateur `acs.ats`
   (si pris, choisir `acs.ats.demo` ou similaire — reporter le choix dans la
   configuration).
3. Retenir le mot de passe : il ne sera **jamais** utilisé par l'application.
   Un mot de passe d'application (étape 3) sera généré à sa place.

---

## 2. Activer la validation en deux étapes

Un mot de passe d'application ne peut être généré que si la validation en
deux étapes est active sur le compte.

1. Se rendre sur <https://myaccount.google.com/security>.
2. Section « Comment vous connectez-vous à Google » → activer
   « Validation en deux étapes ».
3. Suivre l'assistant (ajout d'un numéro de téléphone ou d'une clé de sécurité).

---

## 3. Générer un mot de passe d'application

Google n'autorise plus les applications tierces à se connecter en IMAP avec
le mot de passe habituel du compte. Il faut générer un mot de passe dédié.

1. Aller sur <https://myaccount.google.com/apppasswords>.
2. Nommer l'application `ATS-ACS-Backend`.
3. Copier les 16 caractères générés (sans espaces).
4. Reporter cette chaîne dans la variable d'environnement `ATS_MAIL_PASSWORD`.

> **Après passage en production ACS.** Le compte de captation sera à terme
> une adresse du domaine ACS (ex. `recrutement@acs.ma`). S'il s'agit d'un
> compte Google Workspace, les mots de passe d'application ne suffiront
> plus — depuis mai 2025, Workspace impose OAuth 2.0 pour tout accès IMAP
> tiers. Une évolution du connecteur sera nécessaire à ce moment-là ; le
> reste de la chaîne d'ingestion (classification, ingestion, parsing)
> restera inchangé.

---

## 4. Configurer les variables d'environnement

Créer ou compléter un fichier `.env` à la racine du projet (jamais commité) :

```
ATS_MAIL_ENABLED=true
ATS_MAIL_HOST=imap.gmail.com
ATS_MAIL_PORT=993
ATS_MAIL_USERNAME=acs.ats@gmail.com
ATS_MAIL_PASSWORD=xxxxxxxxxxxxxxxx
ATS_MAIL_FOLDER=INBOX
ATS_MAIL_POLL_MS=60000
ATS_MAIL_DEFAULT_DEPARTMENT=NON_AFFECTE
```

Redémarrer l'application. Au démarrage, la console affiche :

```
Connecteur email actif : acs.ats@gmail.com @ imap.gmail.com:993 (scrutation toutes les 60000 ms)
```

Si cette ligne n'apparaît pas, `ats.mail.enabled` n'est pas à `true` ou une
variable manque.

---

## 5. Sous-adressage : router les CV par département

Gmail supporte nativement le sous-adressage. Toute adresse de la forme
`local+tag@gmail.com` est livrée dans la boîte `local@gmail.com`, sans
configuration à faire côté Google.

**Convention retenue** : le tag identifie le département destinataire.

| Adresse à publier | Département résolu |
|---|---|
| `acs.ats+cloud@gmail.com` | `CLOUD` |
| `acs.ats+data@gmail.com` | `DATA` |
| `acs.ats+dev@gmail.com` | `DEV` |
| `acs.ats+rh@gmail.com` | `RH` |
| `acs.ats@gmail.com` (sans tag) | `NON_AFFECTE` — la RH réaffecte |

Le connecteur extrait le tag après le `+` et l'utilise comme département.
Ces adresses n'ont **rien à créer** dans Gmail : elles fonctionnent
automatiquement dès l'envoi du premier message.

Aucune limite sur les tags — on peut en inventer autant que voulu, y compris
des tags plus fins (`acs.ats+cloud.junior@gmail.com`) si un besoin apparaît.

---

## 6. Filtres Gmail (optionnels, pour l'audit)

Utiles pour retrouver rapidement les messages captés par département dans
l'interface Gmail elle-même.

1. Ouvrir Gmail → icône engrenage → **Voir tous les paramètres**.
2. Onglet **Filtres et adresses bloquées** → **Créer un filtre**.
3. Champ **À** : `acs.ats+cloud@gmail.com`.
4. **Créer un filtre** → cocher **Appliquer le libellé** → créer un libellé
   `Département/Cloud`.

Répéter pour chaque département. Ces filtres n'ont aucun effet sur le
connecteur — ils servent uniquement à la lisibilité de la boîte Gmail.

---

## 7. Vérifier de bout en bout

1. Envoyer depuis n'importe quelle boîte un message à
   `acs.ats+cloud@gmail.com`, avec un CV PDF en pièce jointe.
2. Attendre au maximum une minute (durée de scrutation).
3. Consulter les logs de l'application. On doit voir :
   ```
   Email reçu : de=..., sujet="...", département=CLOUD
   Pièce jointe CV_Dupont.pdf classée CV
   CV ingéré : id=42, source=EMAIL, clé=DUPONT_Jean_a1b2c3d4.pdf
   ```
4. Le CV apparaît dans l'interface au département CLOUD, statut de
   traitement `RECEIVED` puis `PROCESSED` après extraction.

---

## 8. Cas gérés par le connecteur

| Cas | Comportement |
|---|---|
| Message sans pièce jointe | Journalisé et ignoré (le corps texte est perdu, à traiter en v5) |
| Plusieurs pièces jointes | Chaque PDF/DOCX est classé et ingéré séparément |
| Logo dans la signature (inline) | Filtré au niveau 1 par la marque `Content-ID` |
| Nom de fichier ambigu (`Document1.pdf`) | Analyse du contenu : score CV vs lettre |
| Lettre de motivation seule | Classée `COVER_LETTER`, non ingérée en v4 |
| Diplôme (`attestation.pdf`) | Classé `CERTIFICATE`, non ingéré en v4 |
| PDF scanné (sans texte) | Repli sur le nom de fichier, sinon `UNKNOWN` (ingéré comme CV, à revoir) |
| Doublon du même expéditeur | Non détecté en v4 — chaque envoi crée un nouveau CV |
