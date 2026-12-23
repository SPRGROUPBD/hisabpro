package com.example.data.local

import com.example.domain.model.WalletType

/**
 * Provides structural defaults (categories & initial wallet types) for each new user.
 * Contains ZERO fake/sample transactions.
 */
object DefaultSeeds {

    fun defaultCategories(userId: String): List<CategoryEntity> = listOf(
        // Income categories
        CategoryEntity("inc_salary", userId, "inc_salary", "INCOME", "payments", 0xFF16A34A, false, 1),
        CategoryEntity("inc_business", userId, "inc_business", "INCOME", "storefront", 0xFF0D9488, false, 2),
        CategoryEntity("inc_freelance", userId, "inc_freelance", "INCOME", "laptop", 0xFF2563EB, false, 3),
        CategoryEntity("inc_bonus", userId, "inc_bonus", "INCOME", "redeem", 0xFF7C3AED, false, 4),
        CategoryEntity("inc_gift", userId, "inc_gift", "INCOME", "card_giftcard", 0xFFEC4899, false, 5),
        CategoryEntity("inc_investment", userId, "inc_investment", "INCOME", "trending_up", 0xFF059669, false, 6),
        CategoryEntity("inc_other", userId, "inc_other", "INCOME", "more_horiz", 0xFF64748B, false, 7),

        // Expense categories (all 17 requested)
        CategoryEntity("exp_food", userId, "exp_food", "EXPENSE", "restaurant", 0xFFEF4444, false, 10),
        CategoryEntity("exp_grocery", userId, "exp_grocery", "EXPENSE", "shopping_basket", 0xFFF97316, false, 11),
        CategoryEntity("exp_transport", userId, "exp_transport", "EXPENSE", "directions_bus", 0xFF2563EB, false, 12),
        CategoryEntity("exp_rent", userId, "exp_rent", "EXPENSE", "home", 0xFF7C3AED, false, 13),
        CategoryEntity("exp_electricity", userId, "exp_electricity", "EXPENSE", "bolt", 0xFFF59E0B, false, 14),
        CategoryEntity("exp_gas", userId, "exp_gas", "EXPENSE", "local_fire_department", 0xFFEA580C, false, 15),
        CategoryEntity("exp_water", userId, "exp_water", "EXPENSE", "water_drop", 0xFF06B6D4, false, 16),
        CategoryEntity("exp_internet", userId, "exp_internet", "EXPENSE", "wifi", 0xFF0EA5E9, false, 17),
        CategoryEntity("exp_recharge", userId, "exp_recharge", "EXPENSE", "phone_android", 0xFF10B981, false, 18),
        CategoryEntity("exp_shopping", userId, "exp_shopping", "EXPENSE", "shopping_bag", 0xFFEC4899, false, 19),
        CategoryEntity("exp_medical", userId, "exp_medical", "EXPENSE", "medical_services", 0xFFDC2626, false, 20),
        CategoryEntity("exp_education", userId, "exp_education", "EXPENSE", "school", 0xFF4F46E5, false, 21),
        CategoryEntity("exp_entertainment", userId, "exp_entertainment", "EXPENSE", "movie", 0xFF9333EA, false, 22),
        CategoryEntity("exp_family", userId, "exp_family", "EXPENSE", "family_restroom", 0xFFD97706, false, 23),
        CategoryEntity("exp_travel", userId, "exp_travel", "EXPENSE", "flight", 0xFF0D9488, false, 24),
        CategoryEntity("exp_personal", userId, "exp_personal", "EXPENSE", "person", 0xFF6366F1, false, 25),
        CategoryEntity("exp_other", userId, "exp_other", "EXPENSE", "category", 0xFF64748B, false, 26),

        // System categories
        CategoryEntity("sys_transfer", userId, "sys_transfer", "SYSTEM", "swap_horiz", 0xFF2563EB, false, 90),
        CategoryEntity("sys_refund", userId, "sys_refund", "SYSTEM", "replay", 0xFF0D9488, false, 91)
    )

    fun defaultWallets(userId: String): List<WalletEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            WalletEntity("${userId}_w_cash", userId, "Cash", WalletType.CASH.key, 0L, 0xFF0D9488, true, 1L, false, now, now),
            WalletEntity("${userId}_w_bank", userId, "Bank Account", WalletType.BANK.key, 0L, 0xFF1E293B, false, 1L, false, now, now),
            WalletEntity("${userId}_w_bkash", userId, "bKash", WalletType.BKASH.key, 0L, 0xFFD81B60, false, 1L, false, now, now),
            WalletEntity("${userId}_w_nagad", userId, "Nagad", WalletType.NAGAD.key, 0L, 0xFFEA580C, false, 1L, false, now, now),
            WalletEntity("${userId}_w_rocket", userId, "Rocket", WalletType.ROCKET.key, 0L, 0xFF7C3AED, false, 1L, false, now, now)
        )
    }
}
