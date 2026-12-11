package com.example.studyshelf

import com.example.studyshelf.data.StudyRepository
import com.example.studyshelf.data.Subject
import com.example.studyshelf.logic.StudyShelfService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations

class StudyShelfServiceTest {

    @Mock
    lateinit var mockRepository: StudyRepository

    @InjectMocks
    lateinit var service: StudyShelfService

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
    }

    @Test
    fun addSubjectIfNotExists_whenNewSubject_addsAndReturnsTrue() {
        runBlocking {
            `when`(mockRepository.findSubjectByName("Mobile Computing")).thenReturn(null)
            `when`(mockRepository.addSubject("Mobile Computing", "Android & Flutter")).thenReturn(1L)

            val result = service.addSubjectIfNotExists("Mobile Computing", "Android & Flutter")

            assertTrue(result)
            verify(mockRepository, times(1)).findSubjectByName("Mobile Computing")
            verify(mockRepository, times(1)).addSubject("Mobile Computing", "Android & Flutter")
        }
    }

    @Test
    fun addSubjectIfNotExists_whenDuplicate_doesNotAddAndReturnsFalse() {
        runBlocking {
            val existing = Subject(id = 1, name = "Mobile Computing", description = "Lab")
            `when`(mockRepository.findSubjectByName("Mobile Computing")).thenReturn(existing)

            val result = service.addSubjectIfNotExists("Mobile Computing", "New Desc")

            assertFalse(result)
            verify(mockRepository, times(1)).findSubjectByName("Mobile Computing")
            verify(mockRepository, never()).addSubject("Mobile Computing", "New Desc")
        }
    }

    @Test
    fun addSubjectIfNotExists_whenBlankName_returnsFalseWithoutCallingRepo() {
        runBlocking {
            val result = service.addSubjectIfNotExists("   ", "Empty")

            assertFalse(result)
            verify(mockRepository, never()).findSubjectByName("")
        }
    }

    @Test
    fun getSubjectSummary_whenSubjectsExist_returnsFormattedSummary() {
        runBlocking {
            val fakeSubjects = listOf(
                Subject(id = 1, name = "Mobile Computing"),
                Subject(id = 2, name = "Operating Systems")
            )
            `when`(mockRepository.getAllSubjects()).thenReturn(fakeSubjects)

            val summary = service.getSubjectSummary()

            assertEquals("You have 2 subject(s): Mobile Computing, Operating Systems", summary)
            verify(mockRepository, times(1)).getAllSubjects()
        }
    }

    @Test
    fun deleteSubjectByName_whenFound_deletesAndReturnsTrue() {
        runBlocking {
            val target = Subject(id = 5, name = "Networks")
            `when`(mockRepository.findSubjectByName("Networks")).thenReturn(target)

            val result = service.deleteSubjectByName("Networks")

            assertTrue(result)
            verify(mockRepository, times(1)).deleteSubject(target)
        }
    }

    @Test
    fun deleteSubjectByName_whenNotFound_returnsFalse() {
        runBlocking {
            `when`(mockRepository.findSubjectByName("Physics")).thenReturn(null)

            val result = service.deleteSubjectByName("Physics")

            assertFalse(result)
            verify(mockRepository, times(1)).findSubjectByName("Physics")
        }
    }
}