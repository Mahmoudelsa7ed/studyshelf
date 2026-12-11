package com.example.studyshelf.data

open class StudyRepository(
    private val subjectDao: SubjectDao,
    private val resourceDao: ResourceDao
) {
    // Subject Operations
    open suspend fun getAllSubjects(): List<Subject> =
        subjectDao.getAllSubjects()

    open suspend fun getSubjectById(subjectId: Int): Subject? =
        subjectDao.getSubjectById(subjectId)

    open suspend fun findSubjectByName(name: String): Subject? =
        subjectDao.getAllSubjects().firstOrNull {
            it.name.equals(name.trim(), ignoreCase = true)
        }

    open suspend fun addSubject(name: String, description: String = ""): Long =
        subjectDao.insertSubject(Subject(name = name.trim(), description = description.trim()))

    open suspend fun deleteSubject(subject: Subject) =
        subjectDao.deleteSubject(subject)

    open suspend fun updateSubject(subject: Subject) =
        subjectDao.updateSubject(subject)

    //  Resource Operations
    open suspend fun addResource(resource: Resource) =
        resourceDao.insertResource(resource)

    open suspend fun updateResource(resource: Resource) =
        resourceDao.updateResource(resource)

    open suspend fun getResourcesByCategory(subjectId: Int, category: String): List<Resource> =
        resourceDao.getResourcesByCategory(subjectId, category)

    open suspend fun getResourcesBySubject(subjectId: Int): List<Resource> =
        resourceDao.getResourcesBySubject(subjectId)

    open suspend fun getSubjectWithResources(subjectId: Int): SubjectWithResources? =
        resourceDao.getSubjectWithResources(subjectId)

    open suspend fun getResourceById(resourceId: Int): Resource? =
        resourceDao.getResourceById(resourceId)

    open suspend fun deleteResource(resource: Resource) =
        resourceDao.deleteResource(resource)
}