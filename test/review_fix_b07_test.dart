import 'dart:io';

import 'package:flutter_test/flutter_test.dart';

import 'package:fqapp/pages/about_page.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  test('about page version constant follows pubspec', () {
    final pubspec = File('pubspec.yaml').readAsStringSync();
    final match = RegExp(
      r'^version:\s*([0-9]+(?:\.[0-9]+)+)\+([0-9]+)\s*$',
      multiLine: true,
    ).firstMatch(pubspec);
    expect(match, isNotNull, reason: 'pubspec.yaml must declare a version');
    final expected = '${match!.group(1)} (${match.group(2)})';
    expect(AboutPage.versionText, expected);
  });
}
