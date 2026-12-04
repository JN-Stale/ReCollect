package ph.edu.comteq.recollect.data

// Sample data, added once when the database is first created.
// Deck ids are fixed (1, 2, 3) so each card can point at its deck.
val sampleDecks = listOf(
    Deck(id = 1, name = "Philippine Heroes"),
    Deck(id = 2, name = "Computer Parts"),
    Deck(id = 3, name = "Android Basics")
)

// Short helper so each card fits on one line
private fun card(deckId: Int, title: String, description: String): Flashcard {
    return Flashcard(deckId = deckId, title = title, description = description)
}

val sampleCards = listOf(
    // Deck 1: Philippine Heroes
    card(1, "Jose Rizal", "National hero who wrote Noli Me Tangere"),
    card(1, "Andres Bonifacio", "Founder of the Katipunan"),
    card(1, "Emilio Aguinaldo", "First president of the Philippines; declared independence in 1898"),
    card(1, "Apolinario Mabini", "Called the Sublime Paralytic and the Brains of the Revolution"),
    card(1, "Emilio Jacinto", "Called the Brains of the Katipunan; wrote its Kartilya"),
    card(1, "Gregorio del Pilar", "The boy general who died defending Tirad Pass"),
    card(1, "Melchora Aquino", "Known as Tandang Sora, the Grand Woman of the Revolution"),
    card(1, "Gabriela Silang", "Led the Ilocos revolt after her husband Diego was killed"),
    card(1, "Lapu-Lapu", "Chieftain of Mactan who defeated Magellan in 1521"),
    card(1, "Antonio Luna", "Fiery general of the revolutionary army, killed in Cabanatuan in 1899"),
    card(1, "Juan Luna", "Painter of the Spoliarium"),
    card(1, "Graciano Lopez Jaena", "Founding editor of the newspaper La Solidaridad"),

    // Deck 2: Computer Parts
    card(2, "RAM", "Temporary memory the CPU uses while programs are running"),
    card(2, "Motherboard", "Main circuit board that connects all the components"),
    card(2, "CPU", "The processor, often called the brain of the computer"),
    card(2, "GPU", "Chip that handles graphics and video rendering"),
    card(2, "SSD", "Storage drive with no moving parts that uses flash memory"),
    card(2, "HDD", "Storage drive that uses spinning platters to store data"),
    card(2, "Power Supply", "Converts wall outlet power into the voltages the parts need"),
    card(2, "Thermal Paste", "Compound between the CPU and cooler that helps heat transfer"),
    card(2, "BIOS", "Firmware on the motherboard that starts the computer before the OS loads"),
    card(2, "Cache", "Small, very fast memory built into the CPU"),
    card(2, "USB", "Common port for connecting keyboards, flash drives, and other devices"),
    card(2, "Case", "The enclosure that holds and protects the internal parts"),

    // Deck 3: Android Basics
    card(3, "Kotlin", "Programming language Google prefers for Android development"),
    card(3, "Jetpack Compose", "Android's modern toolkit for building UI with functions"),
    card(3, "Composable", "A function that describes a piece of UI in Compose, such as Text or Button"),
    card(3, "LazyColumn", "Scrolling list that only creates the items visible on screen"),
    card(3, "Scaffold", "Layout with slots for a top bar and the main content"),
    card(3, "TopAppBar", "Bar at the top of a screen with a title and navigation icons"),
    card(3, "State", "Data that makes Compose redraw the screen when it changes"),
    card(3, "remember", "Function that keeps a value between redraws of a composable"),
    card(3, "Room", "Library that makes saving data in an SQLite database easier"),
    card(3, "DAO", "Interface that holds the queries for reading and writing the database"),
    card(3, "ViewModel", "Class that holds screen data and survives screen rotation"),
    card(3, "Intent", "Message used to start another screen or app")
)
