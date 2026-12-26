// 关于页只保留一个入口：官方频道（影视界）。
//
// 旧的简介、版本信息、检查更新、开源许可、源码、反馈、赞助卡片全部移除。
// 版本字符串仍作为常量保留，供播放器诊断等位置引用；测试会校验它和
// pubspec.yaml 保持一致。
import 'package:material_ui/material_ui.dart';
import 'package:url_launcher/url_launcher.dart';

import '../widgets/settings/settings_archive_page.dart';

/// 官方频道（影视界）跳转地址。设置页与「我的」页的「加入我们」入口共用。
const String officialChannelUrl = 'https://pd.qq.com/s/1sgooqme8';

/// 打开官方频道链接；失败时给出可见提示。
Future<void> openOfficialChannel(BuildContext context) async {
  var launched = false;
  try {
    launched = await launchUrl(
      Uri.parse(officialChannelUrl),
      mode: LaunchMode.externalApplication,
    );
  } catch (_) {
    // Show the same visible fallback as the rest of the app.
  }
  if (!launched && context.mounted) {
    ScaffoldMessenger.of(
      context,
    ).showSnackBar(const SnackBar(content: Text('无法打开链接')));
  }
}

class AboutPage extends StatelessWidget {
  const AboutPage({super.key});

  /// Kept in lockstep with pubspec.yaml's `version`.
  static const versionText = '1.0.0 (1)';

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return SettingsArchivePage(
      title: '关于',
      code: 'SYSTEM / ABOUT',
      child: ListView(
        padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 24),
        children: [
          Card(
            clipBehavior: Clip.antiAlias,
            child: InkWell(
              key: const ValueKey('about-official-channel'),
              onTap: () => openOfficialChannel(context),
              child: Padding(
                padding: const EdgeInsets.symmetric(
                  horizontal: 20,
                  vertical: 32,
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    Text(
                      '官方频道',
                      textAlign: TextAlign.center,
                      style: theme.textTheme.headlineSmall?.copyWith(
                            fontWeight: FontWeight.bold,
                          ) ??
                          const TextStyle(
                            fontSize: 22,
                            fontWeight: FontWeight.bold,
                          ),
                    ),
                    const SizedBox(height: 16),
                    Text(
                      '影视界',
                      textAlign: TextAlign.center,
                      style: theme.textTheme.titleLarge ??
                          const TextStyle(fontSize: 18),
                    ),
                    const SizedBox(height: 28),
                    DecoratedBox(
                      decoration: BoxDecoration(
                        color: theme.colorScheme.primary,
                        borderRadius: BorderRadius.circular(12),
                      ),
                      child: Padding(
                        padding: const EdgeInsets.symmetric(
                          horizontal: 12,
                          vertical: 14,
                        ),
                        child: Text(
                          '点击跳转$officialChannelUrl',
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            color: theme.colorScheme.onPrimary,
                            fontSize: 14,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
