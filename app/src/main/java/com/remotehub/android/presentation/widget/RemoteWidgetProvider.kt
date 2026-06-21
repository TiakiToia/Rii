package com.remotehub.android.presentation.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * TODO (ARCHITECTURE.md §7): Glance-based home screen widget.
 *
 * Real implementation needs:
 * 1. A per-widget-instance device binding — store the chosen deviceId via
 *    GlanceStateDefinition (each widget instance on the home screen can
 *    control a different saved device, per spec).
 * 2. A small config Activity launched on widget placement (Glance's
 *    `provideGlance` callback fires before the user has picked a device,
 *    so placement needs to route to a picker before showing real controls).
 * 3. Size-aware layouts for Small/Medium/Large/Full Remote, matching the
 *    spec's four widget sizes — Glance supports this via `SizeMode.Responsive`.
 * 4. Button taps should call straight into a RemoteController via a
 *    lightweight non-ViewModel entry point (widgets can't hold a ViewModel),
 *    e.g. a small `WidgetCommandDispatcher` that resolves the controller via
 *    RemoteControllerFactory and fires send() inside actionRunCallback.
 */
class RemoteWidget : GlanceAppWidget() {
    // override suspend fun provideGlance(context: Context, id: GlanceId) { ... }
}

class RemoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RemoteWidget()
}
