# Veil — Fabric 26.4.1

Veil est une infrastructure de rendu, de shaders et d'éditeur pour Fabric : pipelines de
post-traitement, framebuffers, lumières, particules, éditeur en jeu et inspecteurs.

## Le portage

Ce dépôt est un fork de Killian (PandaRouxGK). La branche de travail est `port/26.4`.
Elle porte Veil de Minecraft 26.3 vers Minecraft 26.4.1 sur Fabric. Rien n'est fusionné
dans la branche par défaut (`26.3`).

## L'amont

- Projet d'origine : [FoundryMC/Veil](https://github.com/FoundryMC/Veil), LGPL-3.0.
- Modèle de dépôt : `nedogimov-m/Veil-Fabric`, branche 26.3.
- Repris : le renderer, le chargeur de shaders, l'éditeur, les pipelines de
  post-traitement, les inspecteurs et les API Fabric. Les notices de dépendance restent
  dans `licenses/`.

## Versions du parc

Minecraft 26.4.1, Fabric Loader 0.20.1, Loom 1.19.7, Fabric API 0.170.0+26.4.1, Sodium
mc26.4-0.9.4-fabric, Java 25, backend Vulkan, GPU Intel Arc A750. Version du mod :
4.3.2-port.1+mc26.4.1.

## Build

```sh
./gradlew assemble --no-configuration-cache
```

Le projet ImGuiMC voisin est inclus par un build composite Gradle. Sortie :
`build/libs/veil-fabric-4.3.2-port.1+mc26.4.1.jar`.

## Le jar

- Fichier : `build/libs/veil-fabric-4.3.2-port.1+mc26.4.1.jar`
- Copie de test : `jars-26.4/veil-fabric-4.3.2-port.1+mc26.4.1.jar`
- Taille : 14 166 993 octets
- SHA-256 : `a1621f31eae2bf6e40072558dee48706b2ca9cbb9b595c873b8122e5804db32b`

Le jar est déjà construit. Il n'a pas été reconstruit pour ce README. Sable embarque déjà
ce jar : une installation Aeronautics complète n'a pas besoin d'une copie en plus.

## Changements du port

- `23e99330` — cible Minecraft 26.4, loader 0.20.1 et Loom 1.19.7.
- `66e2cf7a` — déplace le renderer Veil sur les layouts de passe 26.4.
- `b6793612` — retargète les mixins Veil sur les points d'entrée 26.4.
- `35f135a7` — porte l'intégration Fabric sur les événements de rendu de niveau 26.4.
- `62dc7710` — exécute les pipelines de post-traitement après la fermeture du frame graph.
- `1b869cda` — alloue la source `veil:bloom` et ajoute le pipeline d'extraction du bloom.
- `986b1115` — remplit les charges MRT pour la passe de terrain native.
- `8b37b7eb` — note la cause mesurée du MRT et les nouvelles captures.
- `5a1f5faf` — cible Minecraft 26.4.1 sur Fabric (Fabric API 0.170.0+26.4.1, version
  4.3.2-port.1+mc26.4.1).

Le port 26.4.1 dépend d'ImGuiMC 26.4.1, résolu depuis l'artefact local `~/.m2`.

## Tests fonctionnels 26.4.1

- Bloom, cibles MRT et rechargement des ressources : validés en jeu.

Incertain : les autres points de la session 26.4 ci-dessous n'ont pas été rejoués sur
26.4.1.

Session 26.4, captures dans `26.4Fabric/captures/veil/`, détail dans
`docs/debug-bloom-and-layouts.md` :

- Bloom : `01-bloom-off.png` et `02-bloom-on.png` sont le même point (−147 ; 98 ; 111),
  à minuit, mur de glowstone sur ciel sombre. La seconde a le halo, le sol éclairé et le
  verre.
- Layouts MRT/OIT : `03-layouts-passthrough.png` montre le verre et la glace corrects
  avec deux cibles de couleur et la passe OIT étendue.
- Charges MRT : `04-mrt-targets-before-fix.png` a des cibles vides,
  `04-mrt-targets-after-fix.png` a l'albedo rempli par les textures et la normale remplie
  par l'orientation réelle des faces.
- Rechargement : `06-after-reload-added.png` est correct, halo compris.
- Journal de 254 lignes : zéro trace de pile sous `foundry.veil`, zéro ligne `ERROR` ou
  `FATAL` citant Veil. Les quatre exceptions sont le compte hors ligne (401, Realms).

Compteur de la passe dynamique après correctif : `core/terrain` annonce `mask=2
produced=3`, `core/entity` annonce `mask=3 produced=3`. Avant, le terrain ne recevait rien :
son format de sommet est `VertexFormat[ChunkPosition, ChunkVisibility, BufferStartOffsets]`,
sans `Color`, `Normal` ni `Position`.

L'audit `GAMEPLAY_AUDIT.md` (25 octobre 2026) couvre la 26.3 sous macOS et MoltenVK, pas
la 26.4 ni la 26.4.1. Il n'est pas rejoué ici.

## Ce qui reste ouvert

- Une capture prise juste après l'ajout d'un pipeline est sortie noire ; la suivante du
  même état était correcte. C'est une course de capture, pas un état de rendu.
- Un avertissement reste, sans rapport avec les cibles :
  `Requested post effect does not exist: minecraft:end_of_frame`.
- Non certifié : toutes les injections de shader, le cycle complet de création et de
  sauvegarde de chaque ressource de l'éditeur, et les gros ensembles d'effets.

## Rappel

Rien n'est fusionné dans la branche par défaut. Ce fork vit sur `port/26.4`.

Licence LGPL-3.0 : voir `LICENSE` et les notices dans `licenses/`.
