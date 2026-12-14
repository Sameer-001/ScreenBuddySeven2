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
    NEUTRAL,       // Deadpan half-lidded stare, slight frown
    SMUG_GRIN,     // Cocky eyebrow raise + wide grin (5 copper coins / styling bragging)
    BROKE_PANIC,   // Wide eyes, raised worried brows, wavy/open sweat-drop mouth (Dai Bo rent / angry bride)
    LOVE_STRUCK,   // Soft brows, dreamy glancing eyes, blushing smile (Thirteen!)
    HUNGRY_DROOL,  // Sparkling eyes looking up/side, open happy mouth (beef offal soup)
    BATTLE_FIERCE, // Steep V-brows, sharp narrowed eyes, clenched grit/smirk (Qi scissors / Demon Daggers)
    COLD_ASSASSIN  // Shadowed ruthless glare, glowing red/gold iris shift, cold line mouth (Xuanwu #1)
}

data class BuddyLine(
    val text: String,
    val emotion: FacialEmotion,
    val lookX: Float = 0f, // -1f (left) to +1f (right)
    val lookY: Float = 0f  // -1f (up) to +1f (down)
)

data class BuddyAction(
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
            text = "If an angry bride shows up, tell her I didn't mean to cut the groom's hair too!",
            emotion = FacialEmotion.BROKE_PANIC,
            lookX = 0.5f,
            lookY = 0.1f
        ),
        BuddyLine(
            text = "Steaming beef offal soup sounds amazing right now... keep tapping, I got your back.",
            emotion = FacialEmotion.HUNGRY_DROOL,
            lookX = 0.3f,
            lookY = -0.45f
        ),
        BuddyLine(
            text = "I never finish a hit—mostly because everyone ends up needing a haircut instead.",
            emotion = FacialEmotion.SMUG_GRIN,
            lookX = -0.2f,
            lookY = 0f
        ),
        BuddyLine(
            text = "Thirteen hasn't dropped by the salon today... wait, why am I checking the door?!",
            emotion = FacialEmotion.LOVE_STRUCK,
            lookX = 0.55f,
            lookY = 0.05f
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
            text = "Do not stand in my way unless you wish to test the edge of the Demon Daggers.",
            emotion = FacialEmotion.BATTLE_FIERCE,
            lookX = 0f,
            lookY = 0.1f
        ),
        BuddyLine(
            text = "Amnesia hid the past, not the instinct. Nothing on this screen escapes my sight.",
            emotion = FacialEmotion.COLD_ASSASSIN,
            lookX = -0.45f,
            lookY = 0.15f
        ),
        BuddyLine(
            text = "I protect Chicken Island now. Touch it, and Xuanwu's #1 returns.",
            emotion = FacialEmotion.BATTLE_FIERCE,
            lookX = 0.2f,
            lookY = 0f
        )
    )

    private val barberActions = listOf(
        BuddyAction(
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
}
