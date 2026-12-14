package com.mindattic.rapidread.data

/** A Project Gutenberg plain-text book offered as a one-tap starter read. */
data class SuggestedBook(val title: String, val author: String, val url: String)

/** A curated, stable "top 10" of perennial Project Gutenberg favourites (not a live/volatile feed — a fixed list chosen because it's dependable offline-friendly content for new readers). */
object SuggestedBooks {
    val TOP_GUTENBERG = listOf(
        SuggestedBook("Pride and Prejudice", "Jane Austen", "https://www.gutenberg.org/cache/epub/1342/pg1342.txt"),
        SuggestedBook("Alice's Adventures in Wonderland", "Lewis Carroll", "https://www.gutenberg.org/cache/epub/11/pg11.txt"),
        SuggestedBook("Frankenstein", "Mary Shelley", "https://www.gutenberg.org/cache/epub/84/pg84.txt"),
        SuggestedBook("Moby-Dick", "Herman Melville", "https://www.gutenberg.org/cache/epub/2701/pg2701.txt"),
        SuggestedBook("A Tale of Two Cities", "Charles Dickens", "https://www.gutenberg.org/cache/epub/98/pg98.txt"),
        SuggestedBook("The Adventures of Sherlock Holmes", "Arthur Conan Doyle", "https://www.gutenberg.org/cache/epub/1661/pg1661.txt"),
        SuggestedBook("Dracula", "Bram Stoker", "https://www.gutenberg.org/cache/epub/345/pg345.txt"),
        SuggestedBook("The Picture of Dorian Gray", "Oscar Wilde", "https://www.gutenberg.org/cache/epub/174/pg174.txt"),
        SuggestedBook("Peter Pan", "J. M. Barrie", "https://www.gutenberg.org/cache/epub/16/pg16.txt"),
        SuggestedBook("The Great Gatsby", "F. Scott Fitzgerald", "https://www.gutenberg.org/cache/epub/64317/pg64317.txt"),
    )
}
