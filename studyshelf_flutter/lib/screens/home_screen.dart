import 'package:material_ui/material_ui.dart';

import '../models/study_item.dart';
import '../widgets/item_card.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});
  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  final TextEditingController _subjectController = TextEditingController();
  final TextEditingController _titleController = TextEditingController();
  final List<StudyItem> _items = List.of(StudyItem.sampleItems());
  StudyCategory _selectedNewCategory = StudyCategory.lectures;
  StudyCategory? _activeFilter;
  @override
  void dispose() {
    _subjectController.dispose();
    _titleController.dispose();
    super.dispose();
  }

  void _addItem() {
    final subject = _subjectController.text.trim();
    final title = _titleController.text.trim();
    if (subject.isEmpty || title.isEmpty) return;
    setState(() {
      _items.insert(
        0,
        StudyItem(
          id: DateTime.now().millisecondsSinceEpoch.toString(),
          subjectName: subject,
          title: title,
          category: _selectedNewCategory,
        ),
      );
      _subjectController.clear();
      _titleController.clear();
    });
  }

  void _toggleComplete(String id) {
    setState(() {
      final index = _items.indexWhere((item) => item.id == id);
      if (index != -1) {
        _items[index] = _items[index].copyWith(
          isCompleted: !_items[index].isCompleted,
        );
      }
    });
  }

  void _deleteItem(String id) {
    setState(() {
      _items.removeWhere((item) => item.id == id);
    });
  }

  List<StudyItem> get _filteredItems {
    if (_activeFilter == null) return _items;
    return _items.where((item) => item.category == _activeFilter).toList();
  }

  @override
  Widget build(BuildContext context) {
    final visibleItems = _filteredItems;
    return Scaffold(
      appBar: AppBar(
        title: const Text(
          'StudyShelf',
          style: TextStyle(fontWeight: FontWeight.bold),
        ),
        backgroundColor: Theme.of(context).colorScheme.inversePrimary,
      ),
      body: Padding(
        padding: const EdgeInsets.all(14),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.stretch,
          children: [
            // Add New Item Section
            Card(
              child: Padding(
                padding: const EdgeInsets.all(12),
                child: Column(
                  children: [
                    Row(
                      children: [
                        Expanded(
                          child: TextField(
                            controller: _subjectController,
                            decoration: const InputDecoration(
                              labelText: 'Subject Name',
                              border: OutlineInputBorder(),
                              isDense: true,
                            ),
                          ),
                        ),
                        const SizedBox(width: 8),
                        Expanded(
                          child: TextField(
                            controller: _titleController,
                            decoration: const InputDecoration(
                              labelText: 'Resource / Task Title',
                              border: OutlineInputBorder(),
                              isDense: true,
                            ),
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 10),
                    Row(
                      children: [
                        Expanded(
                          child: DropdownButtonFormField<StudyCategory>(
                            initialValue: _selectedNewCategory,
                            decoration: const InputDecoration(
                              labelText: 'Category',
                              border: OutlineInputBorder(),
                              isDense: true,
                            ),
                            items: StudyCategory.values.map((cat) {
                              return DropdownMenuItem(
                                value: cat,
                                child: Text(cat.label),
                              );
                            }).toList(),
                            onChanged: (val) {
                              if (val != null) {
                                setState(() => _selectedNewCategory = val);
                              }
                            },
                          ),
                        ),
                        const SizedBox(width: 10),
                        ElevatedButton.icon(
                          onPressed: _addItem,
                          icon: const Icon(Icons.add),
                          label: const Text('Add'),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
            ),
            const SizedBox(height: 10),

            SingleChildScrollView(
              scrollDirection: Axis.horizontal,
              child: Row(
                children: [
                  ChoiceChip(
                    label: const Text('All'),
                    selected: _activeFilter == null,
                    onSelected: (_) => setState(() => _activeFilter = null),
                  ),
                  const SizedBox(width: 8),
                  ...StudyCategory.values.map((cat) {
                    return Padding(
                      padding: const EdgeInsets.only(right: 8),
                      child: ChoiceChip(
                        label: Text(cat.label),
                        selected: _activeFilter == cat,
                        onSelected: (_) => setState(() => _activeFilter = cat),
                      ),
                    );
                  }),
                ],
              ),
            ),
            const SizedBox(height: 10),

            Expanded(
              child: visibleItems.isEmpty
                  ? const Center(
                      child: Text('No study items in this category.'),
                    )
                  : ListView.builder(
                      itemCount: visibleItems.length,
                      itemBuilder: (context, index) {
                        final item = visibleItems[index];
                        return ItemCard(
                          item: item,
                          onToggleComplete: () => _toggleComplete(item.id),
                          onDelete: () => _deleteItem(item.id),
                        );
                      },
                    ),
            ),
          ],
        ),
      ),
    );
  }
}
