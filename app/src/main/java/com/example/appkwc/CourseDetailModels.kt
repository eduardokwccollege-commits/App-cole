package com.example.appkwc

import androidx.annotation.DrawableRes

/**
 * A sealed interface to represent all possible item types in the course detail RecyclerView.
 */
sealed interface CourseDetailItem

data class BimesterItem(val title: String) : CourseDetailItem

data class WeekItem(
    val id: String, // Unique ID to track the expanded state
    val title: String,
    var isExpanded: Boolean = false
) : CourseDetailItem

data class MaterialItem(
    val title: String,
    @DrawableRes val icon: Int,
    val dueDate: String? = null
) : CourseDetailItem
