import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../../../app/di.dart';
import '../domain/report_data.dart';

final reportPeriodProvider =
    NotifierProvider<ReportPeriodController, ReportPeriod>(
      ReportPeriodController.new,
    );

class ReportPeriodController extends Notifier<ReportPeriod> {
  @override
  ReportPeriod build() => ReportPeriod.thisMonth;

  void select(ReportPeriod period) => state = period;
}

final reportProvider = AsyncNotifierProvider<ReportController, ReportData>(
  ReportController.new,
);

class ReportController extends AsyncNotifier<ReportData> {
  @override
  Future<ReportData> build() {
    final period = ref.watch(reportPeriodProvider);
    final range = period.rangeFor(DateTime.now());
    return ref
        .watch(reportsRepositoryProvider)
        .fetchReport(start: range.start, endExclusive: range.endExclusive);
  }

  Future<void> refresh() async {
    ref.invalidateSelf();
    await future;
  }
}

/// Reporte de la semana anterior, usado para comparaciones en los insights.
final previousWeekReportProvider =
    AsyncNotifierProvider<PreviousWeekReportController, ReportData?>(
  PreviousWeekReportController.new,
);

/// Estado de la notificación semanal.
class _WeeklyNotificationSettings {
  bool enabled = false;
  int hour = 18;

  _WeeklyNotificationSettings({this.enabled = false, this.hour = 18});
}

class _WeeklyNotificationSettingsNotifier
    extends AsyncNotifier<_WeeklyNotificationSettings> {
  late final SharedPreferences _prefs;

  static const _keyEnabled = 'weekly_notif_enabled';
  static const _keyHour = 'weekly_notif_hour';

  @override
  Future<_WeeklyNotificationSettings> build() async {
    _prefs = await SharedPreferences.getInstance();
    final enabled = _prefs.getBool(_keyEnabled) ?? false;
    final hour = _prefs.getInt(_keyHour) ?? 18;
    return _WeeklyNotificationSettings(enabled: enabled, hour: hour);
  }

  void toggle(bool enabled) {
    state = AsyncValue.data(
      _WeeklyNotificationSettings(
        enabled: enabled,
        hour: state.value?.hour ?? 18,
      ),
    );
    _prefs.setBool(_keyEnabled, enabled);
  }

  void setHour(int hour) {
    state = AsyncValue.data(
      _WeeklyNotificationSettings(
        enabled: state.value?.enabled ?? false,
        hour: hour,
      ),
    );
    _prefs.setInt(_keyHour, hour);
  }
}

final weeklyNotificationSettingsProvider =
    AsyncNotifierProvider<_WeeklyNotificationSettingsNotifier, _WeeklyNotificationSettings>(
      _WeeklyNotificationSettingsNotifier.new,
    );

class PreviousWeekReportController
    extends AsyncNotifier<ReportData?> {
  @override
  Future<ReportData?> build() async {
    final now = DateTime.now();
    final currentWeek = ReportPeriod.thisWeek.rangeFor(now);
    final startOfCurrent = currentWeek.start;

    // Semana anterior: 7 días antes del inicio de la semana actual.
    final previousStart = startOfCurrent.subtract(const Duration(days: 7));
    final previousEnd = startOfCurrent;

    final data = await ref
        .watch(reportsRepositoryProvider)
        .fetchReport(start: previousStart, endExclusive: previousEnd);
    return data.isEmpty ? null : data;
  }

  Future<void> refresh() async {
    ref.invalidateSelf();
    await future;
  }
}
