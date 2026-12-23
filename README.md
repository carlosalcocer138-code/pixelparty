# PixelParty (Cobblemon 1.8.4 / Fabric 1.21.1)

Proyecto base client-side para reemplazar el Party HUD de Cobblemon con sprites 2D.

## Dónde poner los sprites
Coloca tus PNG en:
`src/main/resources/assets/pixelparty/textures/sprites/`
- Por nombre (`charizard.png`) o número de Pokédex (`6.png`)
- Variantes shiny en `shiny/`
- Fallback en `missing.png`

## Compilar
```bash
./gradlew build
```
El `.jar` quedará en `build/libs/pixelparty-1.0.0.jar`.
