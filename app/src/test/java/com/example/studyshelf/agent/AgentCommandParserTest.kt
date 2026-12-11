package com.example.studyshelf.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentCommandParserTest {

    @Test
    fun parse_plainText_returnsNoneCommand() {
        val input = "Hello, how can I help you today?"
        val result = AgentCommandParser.parse(input)

        assertEquals("Hello, how can I help you today?", result.replyText)
        assertEquals(AgentCommand.None, result.command)
    }

    @Test
    fun parse_addSubject_returnsAddSubjectCommand() {
        val input = "Subject added successfully!||ADD_SUBJECT|Computer Science|Core major subject"
        val result = AgentCommandParser.parse(input)

        assertEquals("Subject added successfully!", result.replyText)
        assertTrue(result.command is AgentCommand.AddSubject)
        val cmd = result.command as AgentCommand.AddSubject
        assertEquals("Computer Science", cmd.name)
        assertEquals("Core major subject", cmd.description)
    }

    @Test
    fun parse_addResource_returnsAddResourceCommand() {
        val input = "Resource linked!||ADD_RESOURCE|Physics|Lab Manual|https://example.com/lab.pdf|Labs"
        val result = AgentCommandParser.parse(input)

        assertEquals("Resource linked!", result.replyText)
        assertTrue(result.command is AgentCommand.AddResource)
        val cmd = result.command as AgentCommand.AddResource
        assertEquals("Physics", cmd.subjectName)
        assertEquals("Lab Manual", cmd.title)
        assertEquals("https://example.com/lab.pdf", cmd.url)
        assertEquals("Labs", cmd.category)
    }

    @Test
    fun parse_listSubjects_returnsListSubjectsCommand() {
        val input = "Fetching your subjects...||LIST_SUBJECTS"
        val result = AgentCommandParser.parse(input)

        assertEquals("Fetching your subjects...", result.replyText)
        assertEquals(AgentCommand.ListSubjects, result.command)
    }

    @Test
    fun parse_deleteSubject_returnsDeleteSubjectCommand() {
        val input = "Deleting subject...||DELETE_SUBJECT|Mathematics"
        val result = AgentCommandParser.parse(input)

        assertEquals("Deleting subject...", result.replyText)
        assertTrue(result.command is AgentCommand.DeleteSubject)
        val cmd = result.command as AgentCommand.DeleteSubject
        assertEquals("Mathematics", cmd.name)
    }

    @Test
    fun parse_setBg_returnsSetBgCommand() {
        val input = "Color changed!||SET_BG|#E8F5E9"
        val result = AgentCommandParser.parse(input)

        assertEquals("Color changed!", result.replyText)
        assertTrue(result.command is AgentCommand.SetBg)
        val cmd = result.command as AgentCommand.SetBg
        assertEquals("#E8F5E9", cmd.hexColor)
    }
}
