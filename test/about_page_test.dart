import 'package:material_ui/material_ui.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:fqapp/pages/about_page.dart';
import 'package:fqapp/services/app_theme.dart';

/// 新关于页只呈现官方频道入口，旧的简介 / 版本 / 许可 / 赞助内容全部移除。
void main() {
  Future<void> pumpAbout(WidgetTester tester) async {
    await tester.pumpWidget(
      MaterialApp(
        theme: AppTheme.createTheme(Brightness.light),
        home: const AboutPage(),
      ),
    );
    await tester.pump();
  }

  testWidgets('关于页只显示官方频道与跳转入口', (tester) async {
    await pumpAbout(tester);

    expect(find.text('官方频道'), findsOneWidget);
    expect(find.text('影视界'), findsOneWidget);
    expect(
      find.text('点击跳转https://pd.qq.com/s/1sgooqme8'),
      findsOneWidget,
    );
    final channel = find.byKey(const ValueKey('about-official-channel'));
    expect(channel, findsOneWidget);
    expect(tester.widget<InkWell>(channel).onTap, isNotNull);

    for (final removed in [
      '小说 / 短剧 / 漫剧 / 漫画 / 听书聚合客户端',
      '当前版本',
      '检查更新',
      '开源许可',
      '源代码',
      '问题反馈',
      '支持作者',
      '前往爱发电',
      '微信赞赏',
      '仅限个人学习研究使用',
    ]) {
      expect(find.textContaining(removed), findsNothing, reason: removed);
    }
  });

  test('版本常量仍与 pubspec.yaml 保持一致', () {
    expect(AboutPage.versionText, '1.0.0 (1)');
  });
}
