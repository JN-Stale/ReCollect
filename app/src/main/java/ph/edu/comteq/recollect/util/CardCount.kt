package ph.edu.comteq.recollect.util

// "1 card", "2 cards"
fun cardCountText(count: Int): String = if (count == 1) "1 card" else "$count cards"
