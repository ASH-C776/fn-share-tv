package com.kijeye.fnshare.ui

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.kijeye.fnshare.domain.usecase.pinnedScrollDistance

/**
 * 跨行翻页那一次滚动的动画规格（0.34.0）。
 *
 * 这里必须显式给一份：`LocalBringIntoViewSpec` 是整体替换——本文件的对象一旦接管网格，
 * 根上 `TvBringIntoViewRoot` 注入的那份 300ms tween 就再也不会被网格用到，网格实际
 * 落在系统默认弹簧上（时长、曲线都不可控，滚动段长度随距离变化）。
 *
 * 280ms + `(0.16, 1, 0.3, 1)`（自然减速、起步快收尾慢、不回弹）：每按一次上下键，
 * 整屏只在这一段里持续合成，之后彻底静止——「干脆地挪一下」，与相册墙的手感统一。
 */
private val RowScrollSpec = tween<Float>(280, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))

/**
 * 照片网格的「浮动焦点」滚动规则：把获得焦点的格子顶边拉回视口四成高度处。
 *
 * 系统默认规则是「格子已经完整可见就返回 0」——焦点因此会一路滑到屏幕下沿才开始
 * 翻页。换成这里的实现后，每按一次上下键，画面滚动的距离正好等于一行，于是焦点框
 * 在屏幕上位置不变、照片从下往上涌；滚到列表两端滚不动时，焦点才自然继续走。
 *
 * 只覆写纵向主轴的 [BringIntoViewSpec.calculateScrollDistance]：
 * - 左右换格不会触发纵向滚动计算，所以横向导航完全不受影响；
 * - `scrollAnimationSpec` 在这里补上网格自己的那份（见 [RowScrollSpec]），
 *   不然会静默落回系统默认弹簧。
 *
 * 算式本身在 domain 的 `pinnedScrollDistance` 里，用单测钉死；这里只做 Compose 适配。
 */
private object PinnedFocusBringIntoViewSpec : BringIntoViewSpec {
    override val scrollAnimationSpec: AnimationSpec<Float>
        get() = RowScrollSpec

    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        // 视口还没量出来（首帧）时不要瞎算，交给下一帧。
        if (containerSize <= 0f) return 0f
        return pinnedScrollDistance(offset, containerSize)
    }
}

/**
 * 把 [PinnedFocusBringIntoViewSpec] 局部装进 [content] 的 Compose 子树。
 *
 * 用 `CompositionLocalProvider` 而不是全局设置：只有照片网格换了滚动规则，
 * 相册墙、设置页这些地方还是系统默认行为。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PinnedFocusScroll(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalBringIntoViewSpec provides PinnedFocusBringIntoViewSpec,
        content = content,
    )
}
