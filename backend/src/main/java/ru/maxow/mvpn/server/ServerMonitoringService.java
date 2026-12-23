package ru.maxow.mvpn.server;

public interface ServerMonitoringService {
  void updateServersMetrics();

  void refreshServersMetrics();

  boolean isMetricsUpdateInProgress();
}
