enum StudyCategory {
  lectures('Lectures'),
  labs('Labs'),
  tasks('Tasks');

  final String label;
  const StudyCategory(this.label);
}

class StudyItem {
  final String id;
  final String subjectName;
  final String title;
  final String url;
  final StudyCategory category;
  final bool isCompleted;

  const StudyItem({
    required this.id,
    required this.subjectName,
    required this.title,
    this.url = '',
    required this.category,
    this.isCompleted = false,
  });

  StudyItem copyWith({
    String? subjectName,
    String? title,
    String? url,
    StudyCategory? category,
    bool? isCompleted,
  }) {
    return StudyItem(
      id: id,
      subjectName: subjectName ?? this.subjectName,
      title: title ?? this.title,
      url: url ?? this.url,
      category: category ?? this.category,
      isCompleted: isCompleted ?? this.isCompleted,
    );
  }

  static List<StudyItem> sampleItems() {
    return const [
      StudyItem(
        id: '1',
        subjectName: 'Mobile Computing',
        title: 'Lab 07 - Gemini Agentic Control',
        url: 'https://aistudio.google.com',
        category: StudyCategory.labs,
      ),
      StudyItem(
        id: '2',
        subjectName: 'Mobile Computing',
        title: 'Lab 08 - Flutter Basics',
        url: 'https://docs.flutter.dev',
        category: StudyCategory.lectures,
      ),
      StudyItem(
        id: '3',
        subjectName: 'Operating Systems',
        title: 'Submit Phase 2 Unit Tests',
        category: StudyCategory.tasks,
      ),
    ];
  }
}
