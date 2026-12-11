package com.example.studyshelf.logic

import com.example.studyshelf.data.StudyRepository

class StudyShelfService(
    private val repository: StudyRepository
) {

    suspend fun addSubjectIfNotExists(name: String, description: String = ""): Boolean {
        val cleanName = name.trim()
        val cleanDesc = description.trim()
        if (cleanName.isEmpty()) return false

        val existing = repository.findSubjectByName(cleanName)
        if (existing != null) return false

        repository.addSubject(cleanName, cleanDesc)
        return true
    }


    suspend fun getSubjectSummary(): String {
        val subjects = repository.getAllSubjects()
        if (subjects.isEmpty()) return "No subjects saved yet."
        val names = subjects.joinToString(", ") { it.name }
        return "You have ${subjects.size} subject(s): $names"
    }


    suspend fun deleteSubjectByName(name: String): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return false

        val subject = repository.findSubjectByName(cleanName) ?: return false
        repository.deleteSubject(subject)
        return true
    }
}