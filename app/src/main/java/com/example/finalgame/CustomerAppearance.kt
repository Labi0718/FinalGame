package com.example.finalgame

import androidx.annotation.DrawableRes

internal enum class CustomerAppearance(
    @DrawableRes private val normal: Int,
    @DrawableRes private val impatient: Int,
    @DrawableRes private val angry: Int,
    @DrawableRes private val happy: Int,
) {
    ADVENTURER(
        R.drawable.workshop_customer_01_normal, R.drawable.workshop_customer_01_impatient,
        R.drawable.workshop_customer_01_angry, R.drawable.workshop_customer_01_happy,
    ),
    MAGE(
        R.drawable.workshop_customer_02_normal, R.drawable.workshop_customer_02_impatient,
        R.drawable.workshop_customer_02_angry, R.drawable.workshop_customer_02_happy,
    ),
    KNIGHT(
        R.drawable.workshop_customer_03_normal, R.drawable.workshop_customer_03_impatient,
        R.drawable.workshop_customer_03_angry, R.drawable.workshop_customer_03_happy,
    );

    @DrawableRes
    fun sprite(mood: CustomerMood): Int = when (mood) {
        CustomerMood.NORMAL -> normal
        CustomerMood.IMPATIENT -> impatient
        CustomerMood.ANGRY, CustomerMood.LEAVING -> angry
        CustomerMood.HAPPY -> happy
    }
}
