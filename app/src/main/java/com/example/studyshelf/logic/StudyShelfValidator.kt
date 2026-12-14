package com.example.studyshelf.logic

object StudyShelfValidator {

    val ALLOWED_CATEGORIES: List<String> = listOf("Lectures", "Labs", "Tasks")

    /** Valid if the trimmed name is 2 to 50 characters. */
    fun isValidSubjectName(name: String): Boolean {
        val trimmed = name.trim()
        return trimmed.length in 2..50
    }

    /** Valid if it starts with http:// or https://, has a dot and no spaces. */
    fun isValidResourceUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed.contains(" ")) return false

        val hasProtocol = trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
        if (!hasProtocol) return false

        val hostPart = trimmed.substringAfter("://")
        return hostPart.isNotEmpty() && hostPart.contains(".")
    }

    /** Valid only if it matches one of the three categories. */
    fun isValidCategory(category: String): Boolean =
        normalizeCategory(category) != null

    /** Returns the standard category name, or null if invalid. */
    fun normalizeCategory(category: String): String? {
        val clean = category.trim()
        return ALLOWED_CATEGORIES.firstOrNull { it.equals(clean, ignoreCase = true) }
    }

    /** Returns null if everything is valid, otherwise an error message. */
    fun validateResourceInput(title: String, url: String, category: String): String? {
        if (title.trim().length < 2) return "Resource title must be at least 2 characters."
        if (!isValidResourceUrl(url)) return "Please enter a valid URL starting with http:// or https://."
        if (!isValidCategory(category)) return "Category must be one of: Lectures, Labs, Tasks."
        return null
    }
}