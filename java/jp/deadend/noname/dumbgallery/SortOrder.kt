package jp.deadend.noname.dumbgallery

import android.content.Context

enum class SortOrder(private val labelID: Int) {
    DATE_DESC(R.string.enum_sortorder_date_desc),
    DATE_ASC(R.string.enum_sortorder_date_asc),
    NAME_DESC(R.string.enum_sortorder_name_desc),
    NAME_ASC(R.string.enum_sortorder_name_asc),
    RANDOM(R.string.enum_sortorder_random);

    fun getLabel(context: Context) = context.getString(labelID)
}