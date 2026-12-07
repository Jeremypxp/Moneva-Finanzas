import 'dart:async';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

/// Servicio de notificaciones locales para el resumen semanal.
///
/// Usa platform channels (MethodChannel) para comunicarse con el código nativo
/// de Android. No envía datos a ningún servidor; todo se procesa en el dispositivo.
class NotificationService {
  NotificationService._();
  static final NotificationService instance = NotificationService._();

  static const platform = MethodChannel('moneva.finanzas.app/notifications');

  bool _initialized = false;

  /// Notifica la ruta a la que navegar al tocar una notificación entrante.
  final ValueNotifier<String?> notificationTapRoute = ValueNotifier<String?>(null);

  Future<void> initialize() async {
    if (_initialized) {
      return;
    }
    _initialized = true;
  }

  /// Programa la notificación semanal para los domingos a la [hour]:00.
  /// Si [enabled] es false, cancela cualquier notificación programada.
  Future<void> scheduleWeekly({
    required bool enabled,
    required int hour,
  }) async {
    await initialize();
    await platform.invokeMethod('scheduleWeekly', {
      'enabled': enabled,
      'hour': hour,
    });
  }

  /// Solicita el permiso de notificaciones (Android 13+).
  Future<bool> requestPermission() async {
    await initialize();
    final result = await platform.invokeMethod<bool>('requestPermission');
    return result ?? false;
  }

  /// Abre los ajustes de la aplicación en Android para permitir al usuario
  /// gestionar los permisos de notificaciones manualmente.
  Future<void> openAppSettings() async {
    await initialize();
    await platform.invokeMethod('openAppSettings');
  }

  /// Cancela todas las notificaciones programadas.
  Future<void> cancelAll() async {
    await initialize();
    await platform.invokeMethod('cancelAll');
  }
}
