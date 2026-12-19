import 'package:flutter_test/flutter_test.dart';
import 'package:material_ui/material_ui.dart';
import 'package:studyshelf_flutter/main.dart';

void main() {
  testWidgets('HomeScreen adds a new study item', (WidgetTester tester) async {
    await tester.pumpWidget(const StudyShelfApp());
    expect(find.text('StudyShelf'), findsOneWidget);

    await tester.enterText(find.byType(TextField).at(0), 'AI');
    await tester.enterText(find.byType(TextField).at(1), 'Lecture 05 Notes');
    await tester.tap(find.text('Add'));
    await tester.pump();

    expect(find.text('Lecture 05 Notes'), findsOneWidget);
  });
}
