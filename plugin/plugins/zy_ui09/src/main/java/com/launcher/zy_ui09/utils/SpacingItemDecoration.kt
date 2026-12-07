package com.launcher.zy_ui09.utils

import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView

/**
 * [RecyclerView] 列表项间距装饰器。
 *
 * - [horizontalSpacing]：每项右侧间距；[firstItemLeadingSpacing] 为 true 时首项额外加左侧间距
 * - [verticalSpacing]：每项上下间距
 */
class SpacingItemDecoration(
    private val horizontalSpacing: Int = 0,
    private val verticalSpacing: Int = 0,
    private val firstItemLeadingSpacing: Boolean = true
) : RecyclerView.ItemDecoration() {

    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        val position = parent.getChildAdapterPosition(view)
        outRect.left = if (firstItemLeadingSpacing && position == 0) horizontalSpacing else 0
        outRect.right = horizontalSpacing
        outRect.top = verticalSpacing
        outRect.bottom = verticalSpacing
    }
}
