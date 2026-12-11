package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.circuit.model.ToolMode
import com.example.circuit.ui.BottomCircuitDock
import com.example.circuit.ui.CircuitCanvas
import com.example.circuit.ui.RightBuildControls
import com.example.circuit.ui.TopComponentInfoBar
import com.example.circuit.viewmodel.CircuitViewModel
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CircuitryTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    )
    setContent {
      CircuitryTheme {
        CircuitryGameScreen()
      }
    }
  }
}

@Composable
fun CircuitryGameScreen(viewModel: CircuitViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  // Handle back press gracefully to cancel pending build or exit active tool mode
  BackHandler(
    enabled = uiState.pendingPlacement != null || uiState.activeTool != ToolMode.INTERACT,
  ) {
    if (uiState.pendingPlacement != null) {
      viewModel.cancelPendingPlacement()
    } else if (uiState.activeTool != ToolMode.INTERACT) {
      viewModel.selectTool(uiState.activeTool)
    }
  }

  Box(
    modifier = Modifier.fillMaxSize().background(AmoledBlack),
  ) {
    // 1. Pure Black AMOLED Grid Canvas with unconditional panning
    CircuitCanvas(
      uiState = uiState,
      onPan = viewModel::panBy,
      onZoom = viewModel::zoomBy,
      onGridTap = viewModel::onGridTap,
      onNodeTapped = viewModel::onNodeTapped,
      onConnectNodes = viewModel::connectNodes,
      modifier = Modifier.fillMaxSize(),
    )

    // 2. Clear Top: ONLY informational component when a component is selected
    TopComponentInfoBar(
      selectedComponent = uiState.selectedComponent,
      wires = uiState.wires,
      modifier = Modifier.align(Alignment.TopCenter),
    )

    // 3. Side Right: Double-step build Confirm (Green), Cancel (Gray), Rotate
    RightBuildControls(
      pendingPlacement = uiState.pendingPlacement,
      onConfirm = viewModel::confirmPendingPlacement,
      onCancel = viewModel::cancelPendingPlacement,
      onRotate = viewModel::rotatePendingPlacement,
      modifier = Modifier.align(Alignment.CenterEnd),
    )

    // 4. Bottom: Build panel with connected category logos, Config partial panel, & Tool Dock
    BottomCircuitDock(
      activeTool = uiState.activeTool,
      activeCategory = uiState.activeCategory,
      selectedBuildType = uiState.selectedBuildType,
      selectedComponent = uiState.selectedComponent,
      wires = uiState.wires,
      statusHint = uiState.statusHint,
      statusHintIsError = uiState.statusHintIsError,
      onSelectTool = viewModel::selectTool,
      onSelectCategory = viewModel::selectCategory,
      onSelectBuildType = viewModel::selectBuildComponent,
      onRotateSelected = viewModel::rotateSelectedComponent,
      onDeleteSelected = viewModel::deleteSelectedComponent,
      onClearWiresSelected = viewModel::clearWiresForSelected,
      onUpdateCounterStep = viewModel::updateCounterStep,
      onResetCounter = viewModel::resetCounterValue,
      onUpdateButtonToggleable = viewModel::updateButtonToggleable,
      onUpdateScreenCustomText = viewModel::updateScreenCustomText,
      onUpdate8x8Config = viewModel::update8x8Config,
      onUpdateRoundDecimals = viewModel::updateRoundDecimals,
      onClear8x8Pixels = viewModel::clear8x8Pixels,
      modifier = Modifier.align(Alignment.BottomCenter),
    )
  }
}
