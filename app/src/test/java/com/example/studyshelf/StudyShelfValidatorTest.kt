package com.example.studyshelf

import com.example.studyshelf.logic.StudyShelfValidator
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasItem
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class StudyShelfValidatorTest {

    private lateinit var validTitle: String
    private lateinit var validUrl: String
    private lateinit var validCategory: String

    @Before
    fun setUp() {
        validTitle = "Lab 06 - JUnit & Mockito"
        validUrl = "https://developer.android.com/training/testing"
        validCategory = "Labs"
    }

    @After
    fun tearDown() {
        validTitle = ""
        validUrl = ""
        validCategory = ""
    }

    @Test
    fun isValidSubjectName_withValidName_returnsTrue() {
        assertTrue(StudyShelfValidator.isValidSubjectName("Mobile Computing"))
        assertTrue(StudyShelfValidator.isValidSubjectName(" OS "))
    }

    @Test
    fun isValidSubjectName_withBlankOrTooShort_returnsFalse() {
        assertFalse(StudyShelfValidator.isValidSubjectName(""))
        assertFalse(StudyShelfValidator.isValidSubjectName("   "))
        assertFalse(StudyShelfValidator.isValidSubjectName("A"))
    }

    @Test
    fun isValidSubjectName_withTooLongName_returnsFalse() {
        val longName = "X".repeat(51)
        assertFalse(StudyShelfValidator.isValidSubjectName(longName))
    }

    @Test
    fun isValidResourceUrl_withValidHttpAndHttps_returnsTrue() {
        assertTrue(StudyShelfValidator.isValidResourceUrl("https://github.com/Mahmoudelsa7ed/studyshelf"))
        assertTrue(StudyShelfValidator.isValidResourceUrl("http://example.com/notes.pdf"))
    }

    @Test
    fun isValidResourceUrl_withInvalidFormat_returnsFalse() {
        assertFalse(StudyShelfValidator.isValidResourceUrl("not-a-url"))
        assertFalse(StudyShelfValidator.isValidResourceUrl("ftp://files.example.com"))
        assertFalse(StudyShelfValidator.isValidResourceUrl("https://example.com/my notes"))
    }

    @Test
    fun normalizeCategory_isCaseInsensitiveAndMatchesAllowedList() {
        assertEquals("Lectures", StudyShelfValidator.normalizeCategory("lectures"))
        assertEquals("Labs", StudyShelfValidator.normalizeCategory(" LABS "))
        assertEquals("Tasks", StudyShelfValidator.normalizeCategory("Tasks"))
        assertNull(StudyShelfValidator.normalizeCategory("Exams"))
    }

    @Test
    fun allowedCategories_containsAllThreeCoreSections() {
        assertThat(StudyShelfValidator.ALLOWED_CATEGORIES, hasItem("Lectures"))
        assertThat(StudyShelfValidator.ALLOWED_CATEGORIES, hasItem("Labs"))
        assertThat(StudyShelfValidator.ALLOWED_CATEGORIES, hasItem("Tasks"))
        assertThat(StudyShelfValidator.ALLOWED_CATEGORIES.size, equalTo(3))
    }

    @Test
    fun validateResourceInput_whenAllFieldsValid_returnsNull() {
        val error = StudyShelfValidator.validateResourceInput(validTitle, validUrl, validCategory)
        assertNull(error)
    }

    @Test
    fun validateResourceInput_whenUrlInvalid_returnsUrlErrorMessage() {
        val error = StudyShelfValidator.validateResourceInput(validTitle, "bad-link", validCategory)
        assertNotNull(error)
        assertThat(error!!, containsString("URL"))
    }

    @Test
    fun validateResourceInput_whenCategoryInvalid_returnsCategoryErrorMessage() {
        val error = StudyShelfValidator.validateResourceInput(validTitle, validUrl, "Random")
        assertNotNull(error)
        assertThat(error!!, containsString("Lectures, Labs, Tasks"))
    }
}