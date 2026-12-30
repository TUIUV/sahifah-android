import 'package:flutter_test/flutter_test.dart';
import 'package:sahifah_app/main.dart';

void main() {
  testWidgets('SahifahApp smoke test', (WidgetTester tester) async {
    expect(const SahifahApp(), isNotNull);
  });
}
