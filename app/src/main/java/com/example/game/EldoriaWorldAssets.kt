package com.example.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import com.example.R

@Immutable
data class EldoriaWorldAssets(
    // Isometric 3D Terrain Tiles (256x168, diamond top at (128,0)-(256,64)-(128,128)-(0,64))
    val tileHubStone: ImageBitmap,
    val tileHubRoad: ImageBitmap,
    val tileForestGrass: ImageBitmap,
    val tileForestDirt: ImageBitmap,
    val tileFrostIce: ImageBitmap,
    val tileAshObsidian: ImageBitmap,
    val tileDungeonShadow: ImageBitmap,
    val tileWallBorder: ImageBitmap,
    // Environment & Architectural Props (CC0 Kenney)
    val propPine: ImageBitmap,
    val propOak: ImageBitmap,
    val propRock: ImageBitmap,
    val propCastleWall: ImageBitmap,
    val propArch: ImageBitmap,
    val propBanner: ImageBitmap,
    val propLightpost: ImageBitmap,
    val propStairs: ImageBitmap,
    // 4 Hero Class Sprites
    val heroKnight: ImageBitmap,
    val heroMage: ImageBitmap,
    val heroShadow: ImageBitmap,
    val heroPriest: ImageBitmap,
    // 4 Fantasy Monster & Boss Sprites
    val mobGoblin: ImageBitmap,
    val mobYeti: ImageBitmap,
    val mobDemon: ImageBitmap,
    val mobDragon: ImageBitmap
)

@Composable
fun rememberEldoriaWorldAssets(): EldoriaWorldAssets {
    val tileHubStone = ImageBitmap.imageResource(R.drawable.iso_tile_hub_stone)
    val tileHubRoad = ImageBitmap.imageResource(R.drawable.iso_tile_hub_road)
    val tileForestGrass = ImageBitmap.imageResource(R.drawable.iso_tile_forest_grass)
    val tileForestDirt = ImageBitmap.imageResource(R.drawable.iso_tile_forest_dirt)
    val tileFrostIce = ImageBitmap.imageResource(R.drawable.iso_tile_frost_ice)
    val tileAshObsidian = ImageBitmap.imageResource(R.drawable.iso_tile_ash_obsidian)
    val tileDungeonShadow = ImageBitmap.imageResource(R.drawable.iso_tile_dungeon_shadow)
    val tileWallBorder = ImageBitmap.imageResource(R.drawable.iso_tile_wall_border)

    val propPine = ImageBitmap.imageResource(R.drawable.iso_prop_pine)
    val propOak = ImageBitmap.imageResource(R.drawable.iso_prop_oak)
    val propRock = ImageBitmap.imageResource(R.drawable.iso_prop_rock)
    val propCastleWall = ImageBitmap.imageResource(R.drawable.iso_prop_castle_wall)
    val propArch = ImageBitmap.imageResource(R.drawable.iso_prop_arch)
    val propBanner = ImageBitmap.imageResource(R.drawable.iso_prop_banner)
    val propLightpost = ImageBitmap.imageResource(R.drawable.iso_prop_lightpost)
    val propStairs = ImageBitmap.imageResource(R.drawable.iso_prop_stairs)

    val heroKnight = ImageBitmap.imageResource(R.drawable.spr_hero_knight)
    val heroMage = ImageBitmap.imageResource(R.drawable.spr_hero_mage)
    val heroShadow = ImageBitmap.imageResource(R.drawable.spr_hero_shadow)
    val heroPriest = ImageBitmap.imageResource(R.drawable.spr_hero_priest)

    val mobGoblin = ImageBitmap.imageResource(R.drawable.spr_mob_goblin)
    val mobYeti = ImageBitmap.imageResource(R.drawable.spr_mob_yeti)
    val mobDemon = ImageBitmap.imageResource(R.drawable.spr_mob_demon)
    val mobDragon = ImageBitmap.imageResource(R.drawable.spr_mob_dragon)

    return remember {
        EldoriaWorldAssets(
            tileHubStone = tileHubStone,
            tileHubRoad = tileHubRoad,
            tileForestGrass = tileForestGrass,
            tileForestDirt = tileForestDirt,
            tileFrostIce = tileFrostIce,
            tileAshObsidian = tileAshObsidian,
            tileDungeonShadow = tileDungeonShadow,
            tileWallBorder = tileWallBorder,
            propPine = propPine,
            propOak = propOak,
            propRock = propRock,
            propCastleWall = propCastleWall,
            propArch = propArch,
            propBanner = propBanner,
            propLightpost = propLightpost,
            propStairs = propStairs,
            heroKnight = heroKnight,
            heroMage = heroMage,
            heroShadow = heroShadow,
            heroPriest = heroPriest,
            mobGoblin = mobGoblin,
            mobYeti = mobYeti,
            mobDemon = mobDemon,
            mobDragon = mobDragon
        )
    }
}
