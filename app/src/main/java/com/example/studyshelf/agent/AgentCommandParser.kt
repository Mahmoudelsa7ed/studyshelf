package com.example.studyshelf.agent

sealed class AgentCommand {
    object None : AgentCommand()
    data class AddSubject(val name: String, val description: String = "") : AgentCommand()
    data class AddResource(
        val subjectName: String,
        val title: String,
        val url: String,
        val category: String
    ) : AgentCommand()
    object ListSubjects : AgentCommand()
    data class DeleteSubject(val name: String) : AgentCommand()
    data class SetBg(val hexColor: String) : AgentCommand()
}

data class ParsedAgentResponse(
    val replyText: String,
    val command: AgentCommand
)

object AgentCommandParser {

    fun parse(response: String): ParsedAgentResponse {
        if (!response.contains("||")) {
            return ParsedAgentResponse(replyText = response.trim(), command = AgentCommand.None)
        }

        val parts = response.split("||", limit = 2)
        val replyText = parts[0].trim()
        val commandPart = parts.getOrNull(1)?.trim().orEmpty()

        if (commandPart.isBlank()) {
            return ParsedAgentResponse(replyText = replyText, command = AgentCommand.None)
        }

        val tokens = commandPart.split("|")
        val action = tokens[0].trim().uppercase()

        val command = when (action) {
            "ADD_SUBJECT" -> {
                val name = tokens.getOrNull(1)?.trim().orEmpty()
                val desc = tokens.getOrNull(2)?.trim().orEmpty()
                if (name.isNotBlank()) {
                    AgentCommand.AddSubject(name = name, description = desc)
                } else {
                    AgentCommand.None
                }
            }
            "ADD_RESOURCE" -> {
                val subjectName = tokens.getOrNull(1)?.trim().orEmpty()
                val title = tokens.getOrNull(2)?.trim().orEmpty()
                val url = tokens.getOrNull(3)?.trim().orEmpty()
                val rawCategory = tokens.getOrNull(4)?.trim().orEmpty()
                val category = if (rawCategory.equals("Labs", ignoreCase = true)) {
                    "Labs"
                } else if (rawCategory.equals("Tasks", ignoreCase = true)) {
                    "Tasks"
                } else {
                    "Lectures"
                }

                if (subjectName.isNotBlank() && title.isNotBlank()) {
                    AgentCommand.AddResource(
                        subjectName = subjectName,
                        title = title,
                        url = url,
                        category = category
                    )
                } else {
                    AgentCommand.None
                }
            }
            "LIST_SUBJECTS" -> AgentCommand.ListSubjects
            "DELETE_SUBJECT" -> {
                val name = tokens.getOrNull(1)?.trim().orEmpty()
                if (name.isNotBlank()) {
                    AgentCommand.DeleteSubject(name = name)
                } else {
                    AgentCommand.None
                }
            }
            "SET_BG" -> {
                val hexColor = tokens.getOrNull(1)?.trim().orEmpty()
                if (hexColor.isNotBlank()) {
                    AgentCommand.SetBg(hexColor = hexColor)
                } else {
                    AgentCommand.None
                }
            }
            else -> AgentCommand.None
        }

        return ParsedAgentResponse(replyText = replyText, command = command)
    }
}
