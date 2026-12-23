package com.nuvio.tv.data.nuvioc

// [fork] Nuvio C round 46 `taste_v3`: the plainer title of the "Because you…" row (pure, tested in NuvioCRound46Test).


/** "Because you gave X 5 stars" (score 10) / "4.5 stars" (9); null below 9. */
internal fun tasteBecauseTitle(name: String, score: Int?): String? = when (score) {
    10 -> "Because you gave $name 5 stars"
    9 -> "Because you gave $name 4.5 stars"
    else -> null
}
