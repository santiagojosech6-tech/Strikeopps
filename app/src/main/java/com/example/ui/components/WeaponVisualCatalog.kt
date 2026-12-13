package com.example.ui.components

import androidx.annotation.DrawableRes
import com.example.R
import com.example.game.model.WeaponId
import com.example.game.model.WeaponSkin

@DrawableRes
fun WeaponSkin.drawable3dResId(): Int = when (this) {
    WeaponSkin.ORIGINAL -> R.drawable.skin_3d_original
    WeaponSkin.ASIIMOV -> R.drawable.skin_3d_asiimov
    WeaponSkin.DRAGON_LORE -> R.drawable.skin_3d_dragon_lore
    WeaponSkin.HYPER_BEAST -> R.drawable.skin_3d_hyper_beast
    WeaponSkin.PRINTSTREAM -> R.drawable.skin_3d_printstream
    WeaponSkin.TRICOLOR_VNZL -> R.drawable.skin_3d_tricolor_vnzl
}

@DrawableRes
fun WeaponId.drawable3dResId(): Int = when (this) {
    WeaponId.AK47 -> R.drawable.weapon_3d_ak47
    WeaponId.M4A1 -> R.drawable.weapon_3d_m4a1
    WeaponId.FAMAS -> R.drawable.weapon_3d_famas
    WeaponId.SCAR_L -> R.drawable.weapon_3d_scar
    WeaponId.MP5 -> R.drawable.weapon_3d_mp5
    WeaponId.P90 -> R.drawable.weapon_3d_p90
    WeaponId.M249 -> R.drawable.weapon_3d_m249
    WeaponId.AWP -> R.drawable.weapon_3d_awp
    WeaponId.BARRETT50 -> R.drawable.weapon_3d_barrett
    WeaponId.SPAS12 -> R.drawable.weapon_3d_spas12
    WeaponId.DEAGLE -> R.drawable.weapon_3d_deagle
    WeaponId.USPS -> R.drawable.weapon_3d_usps
    WeaponId.PYTHON -> R.drawable.weapon_3d_python
    WeaponId.GLOCK -> R.drawable.weapon_3d_glock
    WeaponId.M9_BERETTA -> R.drawable.weapon_3d_beretta
    WeaponId.FIVE_SEVEN -> R.drawable.weapon_3d_fiveseven
    WeaponId.P250 -> R.drawable.weapon_3d_p250
    WeaponId.TEC9 -> R.drawable.weapon_3d_tec9
    WeaponId.CZ75 -> R.drawable.weapon_3d_cz75
    WeaponId.KNIFE -> R.drawable.weapon_3d_knife
    WeaponId.KARAMBIT -> R.drawable.weapon_3d_karambit
    WeaponId.BUTTERFLY -> R.drawable.weapon_3d_butterfly
    WeaponId.HUNTSMAN -> R.drawable.weapon_3d_huntsman
    WeaponId.KATANA -> R.drawable.weapon_3d_katana
    WeaponId.EVO_MAMBO -> R.drawable.weapon_evo_mambo
    WeaponId.EVO_DRACO_FLAME -> R.drawable.weapon_evo_draco
    WeaponId.EVO_VOID_PULSE -> R.drawable.weapon_evo_void
    WeaponId.EVO_DEAGLE_OMEGA -> R.drawable.weapon_evo_fenix
    WeaponId.EVO_SCYTHE_UMBRA -> R.drawable.weapon_evo_celestial
}
