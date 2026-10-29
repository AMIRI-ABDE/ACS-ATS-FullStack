# Journal des versions — Atlas ATS Backend

---

## v4 — Connecteur email, stockage abstrait, nommage lisible

Version fonctionnelle : nouveau canal d'ingestion (email), refactoring du
stockage physique, classificateur de pièces jointes.

### 1. Abstraction du stockage

**Contexte.** La v3 rangeait les CV sous des noms UUID opaques
(`a1b2c3d4.pdf`) et stockait le chemin absolu du fichier en base. Deux
conséquences : impossible d'identifier un candidat depuis le dossier
serveur, impossible de déplacer l'application sans casser les références.

**Changements.**

- Interface `storage/CvStorageService` : `store`, `retrieve`, `delete`.
  La méthode `delete` prépare EF-4.5 (cycle de vie RGPD).
- Implémentation `storage/LocalCvStorage` : disque local, nommage
  `NOM_Prenom_hash.ext` (ex. `BENALI_Hafsa_a1b2c3d4.pdf`), normalisation
  ASCII, garde contre traversée de chemin, extension validée.
- Migration `V3__add_cv_source_and_storage_key.sql` : colonnes
  `storage_key` et `source`. `stored_file_path` conservée pour les CV
  antérieurs.
- `CvService` et `CvParsingService` ne connaissent plus le disque.
- `CvTextExtractor` gagne une surcharge `extractText(InputStream, name)`.

**Rupture mineure.** `GET /api/cvs/{id}/download` propose désormais le nom
original du fichier (ex. `mon_cv.pdf`) au lieu de la clé de stockage.

### 2. Traçabilité du canal

- Enum `CvSource` (`WEB_FORM`, `EMAIL`, `CANDIDATE_PORTAL`).
- Colonne `source` sur `curriculum_vitae`, indexée (EF-1.5).
- Valeur par défaut `WEB_FORM` pour les lignes existantes.

### 3. Connecteur email (EF-3.1, canal EMAIL)

- `email/MailInboundConfig` : flux Spring Integration IMAP, activé par
  `ats.mail.enabled=true` (désactivé par défaut).
- `email/IncomingMailHandler` : extraction de l'expéditeur, résolution du
  département par sous-adressage Gmail
  (`acs.ats+cloud@gmail.com` → département `CLOUD`), itération sur les
  pièces jointes.
- `email/AttachmentClassifier` : cascade à trois niveaux (structure du
  message, nom de fichier, contenu textuel).
- `enums/AttachmentType` : `CV`, `COVER_LETTER`, `CERTIFICATE`, `UNKNOWN`,
  `IGNORED`. `UNKNOWN` est ingéré comme CV pour ne perdre aucune
  candidature.
- `CvService.ingest` : point d'entrée unique pour les canaux non-HTTP,
  publie le même événement que `upload` — donc même chaîne parsing,
  classification, notification. Rend concret le "point d'entrée unique"
  du cahier des charges.

**Dépendances ajoutées.** `spring-boot-starter-integration`,
`spring-integration-mail`, `jakarta.mail 2.0.1`.

**Documentation.** `docs/EMAIL_CONNECTOR.md` : création du compte Gmail,
2FA, mot de passe d'application, sous-adressage, filtres Gmail, test de
bout en bout, cas gérés.

### 4. Tests

24 cas supplémentaires (70 au total).

| Classe | Cas | Objet |
|---|---|---|
| `AttachmentClassifierTest` | 12 | Filtre structurel, noms explicites vs conflictuels, contenu CV / lettre, ambiguïté UNKNOWN, échec d'extraction, normalisation |
| `LocalCvStorageFilenameTest` | 10 | Format nominal, diacritiques, caractères spéciaux, identité partielle, traversée de chemin, extension forgée, unicité |

### 5. Non fait délibérément

- Ingestion des lettres et diplômes comme documents annexes du dossier
  candidat (prévu v5).
- Détection des doublons d'email (prévu v5).
- OAuth 2.0 Gmail Workspace (nécessaire seulement au moment du passage
  sur une boîte du domaine ACS).

---

## v3 — Corrections de fiabilité et couverture de tests

Version corrective. Aucune fonctionnalité ajoutée, aucun contrat d'API rompu
hors le point 3 ci-dessous (signalé explicitement).

### 1. Correction d'une situation de concurrence au déclenchement du parsing

**Problème.** `CvService.upload()` s'exécute dans une transaction et appelait
directement `cvParsingService.parseAsync()` avant sa validation. Le thread de
parsing ouvre sa propre transaction et pouvait interroger la base avant le
commit de l'upload : le CV était alors introuvable, le traitement abandonné
(`"Parsing annulé : CV introuvable"`), et la candidature restait bloquée au
statut `RECEIVED` indéfiniment. Défaut intermittent, d'autant plus probable
que la charge augmente.

**Correction.** Introduction d'un événement métier consommé après validation
de la transaction.

- Ajout : `event/CvUploadedEvent.java` — événement portant l'identifiant du CV
- Ajout : `event/CvUploadedEventListener.java` — consommation en
  `@TransactionalEventListener(phase = AFTER_COMMIT)`
- Modifié : `service/CvService.java` — la dépendance `CvParsingService` est
  remplacée par `ApplicationEventPublisher` ; l'appel direct devient une
  publication d'événement

**Effet de bord voulu.** Si la transaction d'upload est annulée, l'événement
n'est jamais consommé : aucun parsing n'est lancé sur un CV inexistant.

### 2. Neutralisation du taux d'échec artificiel

**Problème.** La simulation de latence tirait un délai dans `[800, 4000]` ms
comparé à un seuil de 2500 ms, soit environ 37 % de traitements en échec de
façon purement aléatoire. Aggravant : le code attendait la durée complète
avant de constater le dépassement, immobilisant un thread jusqu'à 4 s sur un
pool de 2 threads.

**Correction.**

- Modifié : `service/CvParsingService.java`
  - Nouveau drapeau `simulateLatency` encadrant l'ensemble du bloc de
    simulation
  - L'attente est désormais bornée au seuil d'expiration
    (`sleep(willTimeout ? timeoutMs : simulatedDelay)`) au lieu de la durée
    théorique complète
- Modifié : `application.yml` — ajout de `ats.cv-parsing.simulate-latency`,
  **à `false` par défaut**

**Pour démontrer la mise en file d'attente et le retraitement (EF-3.4, US-11)**,
passer `simulate-latency` à `true` le temps de la démonstration.

### 3. Pagination de la recherche par similarité

**Problème.** `GET /api/cvs/search/similar` renvoyait une liste plafonnée par
un paramètre `limit`, contrairement à la règle de pagination systématique
appliquée partout ailleurs.

**Correction.**

- Modifié : `service/CvSemanticSearchService.java` — `search()` prend un
  `Pageable` et renvoie un `Page<CvSimilarityResult>`
- Modifié : `controller/CvController.java` — le paramètre `limit` est remplacé
  par `@PageableDefault(size = 20) Pageable`

**Rupture de contrat assumée.** La réponse passe d'un tableau JSON à un objet
`Page` (`content`, `totalElements`, `number`, `size`). Le paramètre `limit`
n'est plus reconnu ; utiliser `page` et `size`. Aucun consommateur en
production à ce jour.

**Point de conception.** La pagination est appliquée après le calcul des
scores sur l'ensemble du corpus filtré, et non avant : découper le corpus en
amont ferait que la deuxième page ne contiendrait pas les résultats
réellement classés 21e à 40e.

### 4. Tests unitaires sur la logique métier

**Problème.** `src/test/` était vide.

**Ajouts.** 4 classes, 46 cas de test, sans base de données ni contexte
Spring — dépôts et collaborateurs simulés (Mockito).

| Classe | Cas | Objet |
|---|---|---|
| `CvClassifierTest` | 15 | Détection de spécialité, extraction des années d'expérience (formulation explicite, périodes datées, période en cours), compétences, sérialisation, texte nul, valeurs aberrantes |
| `CvSemanticSearchServiceTest` | 10 | Ordre du classement TF-IDF, exclusion des CV sans recouvrement, borne du score, pagination sur classement complet, requête vide/nulle, corpus vide, CV sans texte extrait |
| `CvServiceDecisionTest` | 14 | Motif obligatoire au rejet, traçabilité auteur/horodatage, statuts interdits en saisie manuelle, réversibilité, signalement des écarts sans écartement automatique, paliers de séniorité |
| `RecruitmentRequestServiceTest` | 7 | Transitions de statut autorisées et interdites, demande introuvable, notification RH à la création |

**Exécution.** `mvn test`

**Non vérifié dans l'environnement de préparation.** L'accès au dépôt Maven
central y étant bloqué, la suite n'a pas pu être exécutée avant livraison :
elle a fait l'objet d'une relecture ligne à ligne, non d'un passage au vert
constaté. À lancer en premier à l'ouverture du projet.

### Périmètre inchangé

Entités, migrations Flyway, sécurité, gestion d'erreurs, contrôleurs autres que
`CvController`, `CvClassifier`, `CvTextExtractor`, `CvRetryScheduler`,
`AsyncConfig`, jeu de données de démonstration : aucune modification.

---

## v2 — Parsing interne et recherche par similarité

- Extraction de texte PDF (PDFBox) et DOCX (Apache POI)
- Classification heuristique : spécialité, compétences, années d'expérience
- Parsing asynchrone avec mise en file d'attente et retraitement planifié
- Recherche par similarité TF-IDF + cosinus
- Migration `V2__add_cv_raw_text.sql` (additive)

Couverture atteinte : EF-3.3 et EF-3.4 passent de non implémentées à
fonctionnelles.

---

## v1 — Socle applicatif

- Architecture en couches (contrôleur, service, dépôt), DTO en frontière d'API
- 9 entités, 8 dépôts, migration Flyway initiale
- Authentification JWT, autorisation par rôle (ADMIN, RH, MANAGER)
- Gestion d'erreurs centralisée, validation des entrées
- Demandes de recrutement, dépôt de CV, décision humaine tracée,
  tableau de bord, notifications
- Profils dev/prod, jeu de données de démonstration
