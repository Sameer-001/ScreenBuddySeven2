package com.screenbuddy.seven

enum class BuddyMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val rankLabel: String,
    val previewResId: Int,
    val accentColor: Int,
    val bubbleBgColor: Int,
    val bubbleTextColor: Int
) {
    BARBER_SEVEN(
        id = "barber",
        title = "Barber Seven (Wu Liuqi)",
        subtitle = "Da Bo J Hair Salon • Rank 17,369",
        rankLabel = "Qi Scissors & Gai-Ba Egg",
        previewResId = R.drawable.avatar_barber_seven,
        accentColor = 0xFF3B82F6.toInt(),
        bubbleBgColor = 0xFF1E293B.toInt(),
        bubbleTextColor = 0xFFF8FAFC.toInt()
    ),
    KILLER_SEVEN(
        id = "killer",
        title = "Shadow Killer Seven",
        subtitle = "Xuanwu Former Rank #1 • Hair Down",
        rankLabel = "Thousand Demon Daggers",
        previewResId = R.drawable.avatar_killer_seven,
        accentColor = 0xFF7C3AED.toInt(),
        bubbleBgColor = 0xFF181028.toInt(),
        bubbleTextColor = 0xFFEDE9FE.toInt()
    )
}

enum class FacialEmotion {
    NEUTRAL,
    SMUG_GRIN,
    BROKE_PANIC,
    LOVE_STRUCK,
    HUNGRY_DROOL,
    BATTLE_FIERCE,
    COLD_ASSASSIN,
    WARM_CARE
}

data class BuddyLine(
    val text: String,
    val emotion: FacialEmotion,
    val lookX: Float = 0f,
    val lookY: Float = 0f
)

data class BuddyAction(
    val id: String,
    val label: String,
    val animationType: String,
    val line: BuddyLine
)

object BuddyRepository {

    fun getRandomLine(mode: BuddyMode): BuddyLine {
        val list = if (mode == BuddyMode.BARBER_SEVEN) barberLines else killerLines
        return list.random()
    }

    fun getActions(mode: BuddyMode): List<BuddyAction> {
        return if (mode == BuddyMode.BARBER_SEVEN) barberActions else killerActions
    }

    fun getCareActions(mode: BuddyMode): List<BuddyAction> {
        return if (mode == BuddyMode.BARBER_SEVEN) barberCareActions else killerCareActions
    }

    fun findActionById(mode: BuddyMode, actionId: String): BuddyAction? {
        return (getActions(mode) + getCareActions(mode)).find { it.id == actionId }
    }

    private val barberLines = listOf(
        BuddyLine(
            text = "Need a trim? Only 5 copper coins—guaranteed not to shave your eyebrows!",
            emotion = FacialEmotion.SMUG_GRIN,
            lookX = 0.35f,
            lookY = -0.1f
        ),
        BuddyLine(
            text = "Dai Bo says we're short on rent again... got any side quests on this screen?!",
            emotion = FacialEmotion.BROKE_PANIC,
            lookX = -0.45f,
            lookY = 0.25f
        ),
        BuddyLine(
            text = "Ranked 17,369 on the Killer List... which basically means full-time hairdresser.",
            emotion = FacialEmotion.NEUTRAL,
            lookX = -0.3f,
            lookY = -0.2f
        ),
        BuddyLine(
            text = "Careful scrolling so fast, you'll mess up my three-spike hairdo!",
            emotion = FacialEmotion.BROKE_PANIC,
            lookX = 0f,
            lookY = -0.55f
        ),
        BuddyLine(
            text = "Steaming beef offal soup sounds amazing right now... keep tapping, I got your back.",
            emotion = FacialEmotion.HUNGRY_DROOL,
            lookX = 0.3f,
            lookY = -0.45f
        ),
        BuddyLine(
            text = "Thirteen hasn't dropped by the salon today... wait, why am I checking the door?!",
            emotion = FacialEmotion.LOVE_STRUCK,
            lookX = 0.55f,
            lookY = 0.05f
        ),
        BuddyLine(
            text = "Hey, don't forget to sip some water—even top hairdressers need hydration!",
            emotion = FacialEmotion.WARM_CARE,
            lookX = 0.15f,
            lookY = 0.1f
        )
    )

    private val killerLines = listOf(
        BuddyLine(
            text = "Tell every killer you know... I am returning to Xuanwu to collect the leader's head.",
            emotion = FacialEmotion.COLD_ASSASSIN,
            lookX = 0f,
            lookY = 0f
        ),
        BuddyLine(
            text = "The Thousand Demon Daggers are composed of a thousand shards—each lethal on command.",
            emotion = FacialEmotion.BATTLE_FIERCE,
            lookX = -0.35f,
            lookY = 0f
        ),
        BuddyLine(
            text = "In Xuanwu, sentiment is a weakness. Keep your eyes sharp.",
            emotion = FacialEmotion.COLD_ASSASSIN,
            lookX = 0.4f,
            lookY = -0.1f
        ),
        BuddyLine(
            text = "I protect Chicken Island now. Touch it, and Xuanwu's #1 returns.",
            emotion = FacialEmotion.BATTLE_FIERCE,
            lookX = 0.2f,
            lookY = 0f
        ),
        BuddyLine(
            text = "A warrior who neglects water and rest dulls their own blade. Drink some water.",
            emotion = FacialEmotion.WARM_CARE,
            lookX = 0f,
            lookY = 0.1f
        )
    )

    private val barberActions = listOf(
        BuddyAction(
            id = "b_scissors",
            label = "✂️ Qi-Controlled Scissors",
            animationType = "SPIN_DASH",
            line = BuddyLine(
                text = "Qi Scissors—launch! Snipping away bad vibes and split ends!",
                emotion = FacialEmotion.BATTLE_FIERCE,
                lookX = 0.4f,
                lookY = -0.2f
            )
        ),
        BuddyAction(
            id = "b_gaiba",
            label = "🥚 Gai-Ba Egg Transform",
            animationType = "BOUNCE_MORPH",
            line = BuddyLine(
                text = "Pop! Gai-Ba Egg activated! Don't look—I haven't picked a disguise yet!",
                emotion = FacialEmotion.BROKE_PANIC,
                lookX = -0.4f,
                lookY = 0.2f
            )
        ),
        BuddyAction(
            id = "b_lock",
            label = "🛡️ Solid as Gold: 7-Day Lock",
            animationType = "SHAKE_GUARD",
            line = BuddyLine(
                text = "Solid as Gold! Seven-Day Lock stance—nothing gets past this guard!",
                emotion = FacialEmotion.BATTLE_FIERCE,
                lookX = 0f,
                lookY = 0f
            )
        ),
        BuddyAction(
            id = "b_haircut",
            label = "💇‍♂️ Gag Haircut Special",
            animationType = "HOP_CHOP",
            line = BuddyLine(
                text = "Snip-snip-snip! Done! A flat-disc pomade cut so solid it doubles as an umbrella!",
                emotion = FacialEmotion.SMUG_GRIN,
                lookX = 0.3f,
                lookY = 0.1f
            )
        )
    )

    private val killerActions = listOf(
        BuddyAction(
            id = "k_daggers",
            label = "🗡️ Thousand Demon Daggers",
            animationType = "SLASH_BURST",
            line = BuddyLine(
                text = "Thousand Demon Daggers—scatter! A thousand fragments tear through the air!",
                emotion = FacialEmotion.BATTLE_FIERCE,
                lookX = 0.35f,
                lookY = 0f
            )
        ),
        BuddyAction(
            id = "k_instinct",
            label = "👁️ Instinct Mode Step",
            animationType = "FLASH_STEP",
            line = BuddyLine(
                text = "Instinct Mode awakened. Moving faster than falling stone.",
                emotion = FacialEmotion.COLD_ASSASSIN,
                lookX = -0.35f,
                lookY = 0f
            )
        ),
        BuddyAction(
            id = "k_ice",
            label = "❄️ Ancient Dark Ice Surge",
            animationType = "AURA_PULSE",
            line = BuddyLine(
                text = "Suppressing the Dark Ice poison... my blade answers only to my will.",
                emotion = FacialEmotion.COLD_ASSASSIN,
                lookX = 0f,
                lookY = -0.15f
            )
        ),
        BuddyAction(
            id = "k_stance",
            label = "⚔️ Xuanwu #1 Stance",
            animationType = "SPIN_DASH",
            line = BuddyLine(
                text = "I am the strongest assassin of Xuanwu. Step aside.",
                emotion = FacialEmotion.BATTLE_FIERCE,
                lookX = 0f,
                lookY = 0f
            )
        )
    )

    private val barberCareActions = listOf(
        BuddyAction(
            id = "bc_water",
            label = "💧 Drink Water Reminder",
            animationType = "HOP_CHOP",
            line = BuddyLine(
                text = "Water break! Grab a glass right now—your brain runs way smoother hydrated!",
                emotion = FacialEmotion.WARM_CARE,
                lookX = 0.2f,
                lookY = 0.1f
            )
        ),
        BuddyAction(
            id = "bc_stretch",
            label = "🧘 Stretch Shoulders & Back",
            animationType = "BOUNCE_MORPH",
            line = BuddyLine(
                text = "Stand up and stretch your arms high! Even Dai Bo stretches between salon shifts!",
                emotion = FacialEmotion.SMUG_GRIN,
                lookX = 0f,
                lookY = -0.35f
            )
        ),
        BuddyAction(
            id = "bc_eyes",
            label = "👀 20-20-20 Eye Rest",
            animationType = "SHAKE_GUARD",
            line = BuddyLine(
                text = "Look away from the phone for 20 seconds—I'll guard your screen while your eyes rest!",
                emotion = FacialEmotion.WARM_CARE,
                lookX = -0.3f,
                lookY = 0f
            )
        ),
        BuddyAction(
            id = "bc_meal",
            label = "🍲 Eat & Recharge Check",
            animationType = "HOP_CHOP",
            line = BuddyLine(
                text = "Have you eaten properly today? Don't skip meals—grab something warm and recharge!",
                emotion = FacialEmotion.HUNGRY_DROOL,
                lookX = 0.25f,
                lookY = -0.15f
            )
        )
    )

    private val killerCareActions = listOf(
        BuddyAction(
            id = "kc_water",
            label = "💧 Drink Water Reminder",
            animationType = "AURA_PULSE",
            line = BuddyLine(
                text = "Drink water now. Even Xuanwu's #1 cannot fight at peak strength while dehydrated.",
                emotion = FacialEmotion.WARM_CARE,
                lookX = 0f,
                lookY = 0.1f
            )
        ),
        BuddyAction(
            id = "kc_stretch",
            label = "🧘 Loosen Tension & Stretch",
            animationType = "FLASH_STEP",
            line = BuddyLine(
                text = "Unclench your jaw, drop your shoulders, and stretch your spine. Stay agile.",
                emotion = FacialEmotion.WARM_CARE,
                lookX = -0.2f,
                lookY = -0.2f
            )
        ),
        BuddyAction(
            id = "kc_eyes",
            label = "👀 Rest Your Eyes",
            animationType = "AURA_PULSE",
            line = BuddyLine(
                text = "Close your eyes for a breath. I will watch the shadows until you return.",
                emotion = FacialEmotion.COLD_ASSASSIN,
                lookX = 0f,
                lookY = 0f
            )
        ),
        BuddyAction(
            id = "kc_meal",
            label = "🍲 Fuel & Recovery",
            animationType = "SHAKE_GUARD",
            line = BuddyLine(
                text = "Eat a proper meal and rest when needed. Strength comes from discipline.",
                emotion = FacialEmotion.WARM_CARE,
                lookX = 0.2f,
                lookY = 0f
            )
        )
    )
}
