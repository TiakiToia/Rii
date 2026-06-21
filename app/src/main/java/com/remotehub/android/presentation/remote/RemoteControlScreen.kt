package com.remotehub.android.presentation.remote

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.remotehub.android.domain.model.DeviceConnectionState
import com.remotehub.android.domain.model.RemoteCapability
import com.remotehub.android.domain.model.RemoteCommand

/**
 * Renders only the control groups the connected device actually supports —
 * this is the payoff of the RemoteCapability design (ARCHITECTURE.md §3): no
 * "dead" buttons for commands a Chromecast, say, can't act on.
 */
@Composable
fun RemoteControlScreen(
    viewModel: RemoteControlViewModel = hiltViewModel(),
) {
    val state by viewModel.connectionState.collectAsState()

    Scaffold(topBar = { TopAppBar(title = { Text("Remote") }) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (val s = state) {
                is DeviceConnectionState.Connecting ->
                    CircularProgressIndicator(modifier = Modifier.fillMaxWidth())

                is DeviceConnectionState.Error ->
                    Text("Couldn't connect: ${s.message}")

                is DeviceConnectionState.Connected -> {
                    if (RemoteCapability.POWER in s.capabilities) {
                        PowerRow(onSend = viewModel::send)
                    }
                    if (RemoteCapability.NAVIGATION in s.capabilities) {
                        NavigationPad(onSend = viewModel::send)
                    }
                    if (RemoteCapability.MEDIA_TRANSPORT in s.capabilities) {
                        MediaRow(onSend = viewModel::send)
                    }
                    if (RemoteCapability.VOLUME in s.capabilities) {
                        VolumeRow(onSend = viewModel::send)
                    }
                }

                is DeviceConnectionState.Disconnected ->
                    Text("Disconnected")
            }
        }
    }
}

@Composable
private fun PowerRow(onSend: (RemoteCommand) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { onSend(RemoteCommand.Power.On) }) { Text("Power On") }
        Button(onClick = { onSend(RemoteCommand.Power.Off) }) { Text("Power Off") }
    }
}

@Composable
private fun NavigationPad(onSend: (RemoteCommand) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Button(onClick = { onSend(RemoteCommand.Navigation.Up) }) { Text("▲") }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(onClick = { onSend(RemoteCommand.Navigation.Left) }) { Text("◀") }
            Button(onClick = { onSend(RemoteCommand.Navigation.Select) }) { Text("OK") }
            Button(onClick = { onSend(RemoteCommand.Navigation.Right) }) { Text("▶") }
        }
        Button(onClick = { onSend(RemoteCommand.Navigation.Down) }) { Text("▼") }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(onClick = { onSend(RemoteCommand.Navigation.Back) }) { Text("Back") }
            Button(onClick = { onSend(RemoteCommand.Navigation.Home) }) { Text("Home") }
        }
    }
}

@Composable
private fun MediaRow(onSend: (RemoteCommand) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { onSend(RemoteCommand.Media.Previous) }) { Text("⏮") }
        Button(onClick = { onSend(RemoteCommand.Media.Play) }) { Text("▶") }
        Button(onClick = { onSend(RemoteCommand.Media.Pause) }) { Text("⏸") }
        Button(onClick = { onSend(RemoteCommand.Media.Next) }) { Text("⏭") }
    }
}

@Composable
private fun VolumeRow(onSend: (RemoteCommand) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { onSend(RemoteCommand.Volume.Down) }) { Text("Vol −") }
        Button(onClick = { onSend(RemoteCommand.Volume.Mute) }) { Text("Mute") }
        Button(onClick = { onSend(RemoteCommand.Volume.Up) }) { Text("Vol +") }
    }
}
