package com.tikk.app.ui.icons

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.tikk.app.R
import com.tikk.app.ui.theme.LocalTikkColors

object AppIcons {
    @DrawableRes val Flame = R.drawable.ic_tikk_flame
    @DrawableRes val Check = R.drawable.ic_tikk_check
    @DrawableRes val Plus = R.drawable.ic_tikk_plus
    @DrawableRes val Close = R.drawable.ic_tikk_close
    @DrawableRes val Bell = R.drawable.ic_tikk_bell
    @DrawableRes val BellOff = R.drawable.ic_tikk_bell_off
    @DrawableRes val Calendar = R.drawable.ic_tikk_calendar
    @DrawableRes val Clock = R.drawable.ic_tikk_clock
    @DrawableRes val Repeat = R.drawable.ic_tikk_repeat
    @DrawableRes val Flag = R.drawable.ic_tikk_flag
    @DrawableRes val Tag = R.drawable.ic_tikk_tag
    @DrawableRes val List = R.drawable.ic_tikk_list
    @DrawableRes val Folder = R.drawable.ic_tikk_folder
    @DrawableRes val Note = R.drawable.ic_tikk_note
    @DrawableRes val Subtask = R.drawable.ic_tikk_subtask
    @DrawableRes val Trash = R.drawable.ic_tikk_trash
    @DrawableRes val Undo = R.drawable.ic_tikk_undo
    @DrawableRes val Edit = R.drawable.ic_tikk_edit
    @DrawableRes val DragHandle = R.drawable.ic_tikk_drag_handle
    @DrawableRes val Search = R.drawable.ic_tikk_search
    @DrawableRes val Filter = R.drawable.ic_tikk_filter
    @DrawableRes val Settings = R.drawable.ic_tikk_settings
    @DrawableRes val Palette = R.drawable.ic_tikk_palette
    @DrawableRes val Moon = R.drawable.ic_tikk_moon
    @DrawableRes val Sun = R.drawable.ic_tikk_sun
    @DrawableRes val Sparkle = R.drawable.ic_tikk_sparkle
    @DrawableRes val Heart = R.drawable.ic_tikk_heart
    @DrawableRes val Trophy = R.drawable.ic_tikk_trophy
    @DrawableRes val Target = R.drawable.ic_tikk_target
    @DrawableRes val Rocket = R.drawable.ic_tikk_rocket
    @DrawableRes val Mountain = R.drawable.ic_tikk_mountain
    @DrawableRes val Book = R.drawable.ic_tikk_book
    @DrawableRes val Dumbbell = R.drawable.ic_tikk_dumbbell
    @DrawableRes val Briefcase = R.drawable.ic_tikk_briefcase
    @DrawableRes val GraduationCap = R.drawable.ic_tikk_graduation_cap
    @DrawableRes val Home = R.drawable.ic_tikk_home
    @DrawableRes val Cart = R.drawable.ic_tikk_cart
    @DrawableRes val Music = R.drawable.ic_tikk_music
    @DrawableRes val Code = R.drawable.ic_tikk_code
    @DrawableRes val GameController = R.drawable.ic_tikk_game_controller
    @DrawableRes val Plant = R.drawable.ic_tikk_plant
    @DrawableRes val Star = R.drawable.ic_tikk_star
    @DrawableRes val Chart = R.drawable.ic_tikk_chart
    @DrawableRes val Backup = R.drawable.ic_tikk_backup
    @DrawableRes val Restore = R.drawable.ic_tikk_restore
    @DrawableRes val Lock = R.drawable.ic_tikk_lock

    val PickerKeys: List<String> = listOf(
        "target", "rocket", "mountain", "sun", "home", "briefcase",
        "graduation_cap", "book", "dumbbell", "code", "music", "cart",
        "plant", "star", "heart", "trophy", "game_controller", "palette"
    )

    @DrawableRes
    fun byKey(key: String?): Int = when (key) {
        "flame" -> Flame
        "sun" -> Sun
        "moon" -> Moon
        "home" -> Home
        "briefcase" -> Briefcase
        "graduation_cap" -> GraduationCap
        "book" -> Book
        "dumbbell" -> Dumbbell
        "code" -> Code
        "music" -> Music
        "cart" -> Cart
        "plant" -> Plant
        "star" -> Star
        "heart" -> Heart
        "trophy" -> Trophy
        "target" -> Target
        "rocket" -> Rocket
        "mountain" -> Mountain
        "game_controller" -> GameController
        "palette" -> Palette
        "folder" -> Folder
        "tag" -> Tag
        else -> Target
    }
}

@Composable
fun TikkIcon(
    @DrawableRes resId: Int,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = LocalTikkColors.current.textPrimary
) {
    Icon(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}

