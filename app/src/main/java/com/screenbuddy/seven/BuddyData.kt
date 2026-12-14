package com.screenbuddy.seven

enum class BuddyMode(
    val id: String,
    val title: String,
    val subtitle: String,
    val rankLabel: String,
    val avatarResId: Int,
    val accentColor: Int,
    val bubbleBgColor: Int,
    val bubbleTextColor: Int
) {
    BARBER_SEVEN(
        id = "barber",
        title = "Barber Seven (Wu Liuqi)",
        subtitle = "Da Bo J Hair Salon • Rank 17,369",
        rankLabel = "Qi Scissors & Gai-Ba Egg",
        avatarResId = R.drawable.avatar_barber_seven,
        accentColor = 0xFF3B82F6.toInt(),
        bubbleBgColor = 0xFF1E293B.toInt(),
        bubbleTextColor = 0xFFF8FAFC.toInt()
    ),
    KILLER_SEVEN(
        id = "killer",
        title = "Shadow Killer Seven",
        subtitle = "Xuanwu Former Rank #1 • Hair Down",
        rankLabel = "Thousand Demon Daggers",
        avatarResId = R.drawable.avatar_killer_seven,
        accentColor = 0xFF7C3AED.toInt(),
        bubbleBgColor = 0xFF181028.toInt(),
        bubbleTextColor = 0xFFEDE9FE.toInt()
    )
}

data class BuddyAction(
    val label: String,
    val animationType: String,
    val quote: String
)

object BuddyRepository {

    fun getRandomComment(mode: BuddyMode): String {
        val list = if (mode == BuddyMode.BARBER_SEVEN) barberComments else killerComments
        return list.random()
    }

    fun getActions(mode: BuddyMode): List<BuddyAction> {
        return if (mode == BuddyMode.BARBER_SEVEN) barberActions else killerActions
    }

    private val barberComments = listOf(
        "Need a trim? Only 5 copper coins—guaranteed not to accidentally shave your eyebrows!",
        "Dai Bo says we need more rent money this month... got any side quests on this screen?",
        "I'm ranked 17,369 on the Killer List, which basically means I'm a full-time hairdresser.",
        "Careful scrolling so fast, you'll mess up my three-spike hairdo!",
        "If an angry bride shows up, tell her I didn't mean to cut the groom's hair too.",
        "Beef offal soup sounds amazing right now... keep tapping, I'll watch your back.",
        "I never finish a hit—mostly because everyone ends up needing therapy or a haircut instead.",
        "Thirteen hasn't dropped by the salon today... wait, why am I looking at the door?!"
    )

    private val killerComments = listOf(
        "Tell every killer you know... I am returning to Xuanwu to collect the leader's head.",
        "The Thousand Demon Daggers are composed of a thousand shards—each lethal on command.",
        "In Xuanwu, sentiment is a weakness. Keep your eyes sharp.",
        "Do not stand in my way unless you wish to test the edge of the Demon Daggers.",
        "Amnesia hid the past, not the instinct. Nothing on this screen escapes my sight.",
        "Shadow Killers follow no mercy—only the target ahead.",
        "I protect Chicken Island now. Touch it, and Xuanwu's #1 returns.",
        "Focus. One strike is all it takes."
    )

    private val barberActions = listOf(
        BuddyAction(
            label = "✂️ Qi-Controlled Scissors",
            animationType = "SPIN_DASH",
            quote = "Qi Scissors—launch! Snipping away bad vibes and split ends!"
        ),
        BuddyAction(
            label = "🥚 Gai-Ba Egg Transform",
            animationType = "BOUNCE_MORPH",
            quote = "Pop! Gai-Ba Egg activated! Don't look—I haven't picked a disguise yet!"
        ),
        BuddyAction(
            label = "🛡️ Solid as Gold: 7-Day Lock",
            animationType = "SHAKE_GUARD",
            quote = "Solid as Gold! Seven-Day Lock stance—nothing gets past this guard!"
        ),
        BuddyAction(
            label = "💇‍♂️ Gag Haircut Special",
            animationType = "HOP_CHOP",
            quote = "Snip-snip-snip! Done! A flat-disc pomade cut so solid it doubles as an umbrella!"
        )
    )

    private val killerActions = listOf(
        BuddyAction(
            label = "🗡️ Thousand Demon Daggers",
            animationType = "SLASH_BURST",
            quote = "Thousand Demon Daggers—scatter! A thousand fragments tear through the air!"
        ),
        BuddyAction(
            label = "👁️ Instinct Mode Step",
            animationType = "FLASH_STEP",
            quote = "Target locked. Moving faster than falling stone."
        ),
        BuddyAction(
            label = "❄️ Ancient Dark Ice Surge",
            animationType = "AURA_PULSE",
            quote = "Suppressing the Dark Ice poison... my blade answers only to my will."
        ),
        BuddyAction(
            label = "⚔️ Xuanwu #1 Stance",
            animationType = "SPIN_DASH",
            quote = "I am the strongest assassin of Xuanwu. Step aside."
        )
    )
}
