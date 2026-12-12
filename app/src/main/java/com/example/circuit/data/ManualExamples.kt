package com.example.circuit.data

import com.example.circuit.model.ComponentType

enum class ManualGraphKind {
  MATH_CURVE,
  LOGIC_WAVEFORM,
  THRESHOLD_COMPARE,
  DISPLAY_MATRIX,
}

data class ComputationRow(
  val inputs: String,
  val output: String,
)

data class ManualEntry(
  val type: ComponentType,
  val formula: String,
  val computations: List<ComputationRow>,
  val graphKind: ManualGraphKind,
  val graphCaption: String,
  val futureUseTitle: String,
  val futureUseRecipe: String,
)

object ManualRepository {

  fun getEntry(type: ComponentType): ManualEntry =
    when (type) {
      ComponentType.SCREEN ->
        ManualEntry(
          type = type,
          formula = "If In is wired: displays live Number or TRUE/FALSE. Otherwise shows configured Custom Text.",
          computations =
            listOf(
              ComputationRow("In = TRUE (wired)", "Displays TRUE"),
              ComputationRow("In = 42.5 (wired)", "Displays 42.5"),
              ComputationRow("Unwired + Custom=\"OK\"", "Displays OK"),
            ),
          graphKind = ManualGraphKind.DISPLAY_MATRIX,
          graphCaption = "Signal priority: Wired Universal input overrides custom text",
          futureUseTitle = "Live Logic Debugger",
          futureUseRecipe = "Wire a Screen to any Gate or Math Out port to inspect live values while testing complex circuits.",
        )

      ComponentType.SCREEN_8X8 ->
        ManualEntry(
          type = type,
          formula = "Lights pixel at integer coordinates (floor(X), floor(Y)) for 0 <= X,Y <= 7. Past positions stay lit.",
          computations =
            listOf(
              ComputationRow("X = 0, Y = 0", "Lights top-left pixel (0,0)"),
              ComputationRow("X = 3, Y = 5", "Lights (3,5); (0,0) stays lit"),
              ComputationRow("X = 8, Y = 2", "Out of bounds (0..7), nothing new"),
            ),
          graphKind = ManualGraphKind.DISPLAY_MATRIX,
          graphCaption = "8x8 coordinate grid (X right 0..7, Y down 0..7) with trail memory",
          futureUseTitle = "Pixel Plotter / Snake Canvas",
          futureUseRecipe = "Connect Dual Button -> two Counters -> X and Y on 8x8 Screen to draw persistent pixel paths.",
        )

      ComponentType.ADD ->
        ManualEntry(
          type = type,
          formula = "Out = A + B (unwired A or B uses its configured constant)",
          computations =
            listOf(
              ComputationRow("A = 4, B = 3", "Out = 7"),
              ComputationRow("A = -2, B = 5", "Out = 3"),
              ComputationRow("A = 10, B = 0.5", "Out = 10.5"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "Linear output y = x + 2 as A varies from -4 to 4 (with B = 2)",
          futureUseTitle = "Score Multiplier Offset",
          futureUseRecipe = "Configure B = 10 as a constant inside Add to shift a Counter output from 0..7 up to 10..17.",
        )

      ComponentType.SUBTRACT ->
        ManualEntry(
          type = type,
          formula = "Out = A - B (B acts as the subtrahend)",
          computations =
            listOf(
              ComputationRow("A = 9, -B = 4", "Out = 5"),
              ComputationRow("A = 3, -B = 7", "Out = -4"),
              ComputationRow("A = 5, -B = -2", "Out = 7"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "Linear output y = x - 2 as A varies from -4 to 4 (with B = 2)",
          futureUseTitle = "Countdown Timer",
          futureUseRecipe = "Set Constant A = 10 and wire a Counter into -B to count down from 10 to 0.",
        )

      ComponentType.DIVIDE ->
        ManualEntry(
          type = type,
          formula = "Out = A ÷ B (outputs 0 with ERR warning when B = 0)",
          computations =
            listOf(
              ComputationRow("A = 12, ÷B = 4", "Out = 3"),
              ComputationRow("A = 7, ÷B = 2", "Out = 3.5"),
              ComputationRow("A = 5, ÷B = 0", "Out = 0 (ERR)"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "Curve y = 6 ÷ x showing rapid growth near 0 (for B = x > 0)",
          futureUseTitle = "2D Grid Row Wrapping",
          futureUseRecipe = "Wire Counter -> Divide (B=8) -> Floor to compute the Y row index for an 8x8 Screen scan.",
        )

      ComponentType.MULTIPLY ->
        ManualEntry(
          type = type,
          formula = "Out = A × B",
          computations =
            listOf(
              ComputationRow("A = 3, ×B = 4", "Out = 12"),
              ComputationRow("A = -2, ×B = 5", "Out = -10"),
              ComputationRow("A = 6, ×B = 0", "Out = 0"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "Scaled slope y = 2 × x as A varies from -4 to 4",
          futureUseTitle = "Step Scaling",
          futureUseRecipe = "Multiply a Counter by 2 or -1 to drive mirrored coordinates on two 8x8 Screens.",
        )

      ComponentType.MODULO ->
        ManualEntry(
          type = type,
          formula = "Out = Remainder of A ÷ B (0 with ERR if B = 0)",
          computations =
            listOf(
              ComputationRow("A = 7, %B = 3", "Out = 1"),
              ComputationRow("A = 8, %B = 8", "Out = 0"),
              ComputationRow("A = 15, %B = 4", "Out = 3"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "Sawtooth wave y = x mod 3 repeating every 3 units",
          futureUseTitle = "Automatic 0..7 Screen Wrap",
          futureUseRecipe = "Wire Counter -> Modulo (B = 8) -> 8x8 Screen X so pixel X wraps back to 0 seamlessly after 7.",
        )

      ComponentType.POWER ->
        ManualEntry(
          type = type,
          formula = "Out = A ^ B (A raised to exponent B)",
          computations =
            listOf(
              ComputationRow("A = 2, ^B = 3", "Out = 8"),
              ComputationRow("A = 5, ^B = 2", "Out = 25"),
              ComputationRow("A = 9, ^B = 0.5", "Out = 3"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "Parabolic curve y = x² as A varies from -3 to 3 (with B = 2)",
          futureUseTitle = "Binary Bit Weights",
          futureUseRecipe = "Set Constant A = 2 and feed a Counter (0, 1, 2, 3) into ^B to generate powers of 2: 1, 2, 4, 8.",
        )

      ComponentType.ABSOLUTE ->
        ManualEntry(
          type = type,
          formula = "Out = |In| (removes negative sign)",
          computations =
            listOf(
              ComputationRow("In = -6", "Out = 6"),
              ComputationRow("In = 4.5", "Out = 4.5"),
              ComputationRow("In = 0", "Out = 0"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "V-shaped graph y = |x| reflecting negative values upward",
          futureUseTitle = "Distance Between Two Counters",
          futureUseRecipe = "Wire (Counter A - Counter B) -> Absolute -> Less Than (B = 2) to detect proximity.",
        )

      ComponentType.NEGATE ->
        ManualEntry(
          type = type,
          formula = "Out = -In (reverses positive/negative sign)",
          computations =
            listOf(
              ComputationRow("In = 5", "Out = -5"),
              ComputationRow("In = -3.2", "Out = 3.2"),
              ComputationRow("In = 0", "Out = 0"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "Inverted slope y = -x flipping positive to negative",
          futureUseTitle = "Reverse Direction Control",
          futureUseRecipe = "Negate a positive offset when toggling direction so an Add block acts as subtraction.",
        )

      ComponentType.COUNTER ->
        ManualEntry(
          type = type,
          formula = "On rising +1 (False -> True): Out += Step. When Rst = True: Out = 0.",
          computations =
            listOf(
              ComputationRow("+1 pulse (Step=1)", "0 -> 1 -> 2"),
              ComputationRow("+1 pulse (Step=5)", "0 -> 5 -> 10"),
              ComputationRow("Rst = TRUE", "Resets Out to 0"),
            ),
          graphKind = ManualGraphKind.LOGIC_WAVEFORM,
          graphCaption = "Step count rising on each +1 pulse and dropping to 0 on Rst",
          futureUseTitle = "Auto-Looping 8-Step Sequencer",
          futureUseRecipe = "Counter -> Equal (B=8) -> Signal Edge -> Counter Rst creates a clean 0..7 repeating cycle.",
        )

      ComponentType.ROUND ->
        ManualEntry(
          type = type,
          formula = "Out = round(In) to configured decimal places (default 0 = nearest whole number)",
          computations =
            listOf(
              ComputationRow("In = 3.6 (dec=0)", "Out = 4"),
              ComputationRow("In = 3.4 (dec=0)", "Out = 3"),
              ComputationRow("In = 3.146 (dec=2)", "Out = 3.15"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "Staircase rounding function snapping inputs to nearest integer",
          futureUseTitle = "Clean Readouts After Division",
          futureUseRecipe = "Place Round after Division before sending values to Screen or Numeral Gates.",
        )

      ComponentType.FLOOR ->
        ManualEntry(
          type = type,
          formula = "Out = greatest integer <= In (always rounds down)",
          computations =
            listOf(
              ComputationRow("In = 3.9", "Out = 3"),
              ComputationRow("In = 2.0", "Out = 2"),
              ComputationRow("In = -1.2", "Out = -2"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "Floor staircase dropping fractional parts downward",
          futureUseTitle = "Integer Grid Indexing",
          futureUseRecipe = "Floor fractional math coordinates before routing into 8x8 Screen X/Y.",
        )

      ComponentType.CEILING ->
        ManualEntry(
          type = type,
          formula = "Out = smallest integer >= In (always rounds up)",
          computations =
            listOf(
              ComputationRow("In = 3.1", "Out = 4"),
              ComputationRow("In = 2.0", "Out = 2"),
              ComputationRow("In = -1.8", "Out = -1"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "Ceiling staircase lifting fractional parts upward",
          futureUseTitle = "Minimum Batch Calculator",
          futureUseRecipe = "Divide item count by container size and pass through Ceiling to find required batches.",
        )

      ComponentType.MIN ->
        ManualEntry(
          type = type,
          formula = "Out = lowest of A and B",
          computations =
            listOf(
              ComputationRow("A = 4, B = 9", "Out = 4"),
              ComputationRow("A = 12, B = 7", "Out = 7"),
              ComputationRow("A = -3, B = 0", "Out = -3"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "Clamped ceiling line y = min(x, 2) capping values at B = 2",
          futureUseTitle = "Upper Bound Clamper (0..7)",
          futureUseRecipe = "Set Constant B = 7 inside Min so an 8x8 Screen X/Y coordinate never exceeds pixel 7.",
        )

      ComponentType.MAX ->
        ManualEntry(
          type = type,
          formula = "Out = highest of A and B",
          computations =
            listOf(
              ComputationRow("A = 4, B = 9", "Out = 9"),
              ComputationRow("A = -5, B = 0", "Out = 0"),
              ComputationRow("A = 6, B = 6", "Out = 6"),
            ),
          graphKind = ManualGraphKind.MATH_CURVE,
          graphCaption = "Clamped floor line y = max(x, 0) blocking negative values",
          futureUseTitle = "Lower Bound Clamper (>= 0)",
          futureUseRecipe = "Set Constant B = 0 inside Max to keep subtracted values clamped at 0 or above.",
        )

      ComponentType.AND ->
        ManualEntry(
          type = type,
          formula = "Out = TRUE only when A = TRUE AND B = TRUE",
          computations =
            listOf(
              ComputationRow("A = 1, B = 1", "Out = TRUE"),
              ComputationRow("A = 1, B = 0", "Out = FALSE"),
              ComputationRow("A = 0, B = 0", "Out = FALSE"),
            ),
          graphKind = ManualGraphKind.LOGIC_WAVEFORM,
          graphCaption = "Waveform: Out pulses high only where A and B overlap high",
          futureUseTitle = "Two-Key Safety Lock",
          futureUseRecipe = "Wire Dual Button (A, B) into AND so an action fires only when both switches are active.",
        )

      ComponentType.OR ->
        ManualEntry(
          type = type,
          formula = "Out = TRUE when A = TRUE OR B = TRUE (or both)",
          computations =
            listOf(
              ComputationRow("A = 0, B = 0", "Out = FALSE"),
              ComputationRow("A = 1, B = 0", "Out = TRUE"),
              ComputationRow("A = 1, B = 1", "Out = TRUE"),
            ),
          graphKind = ManualGraphKind.LOGIC_WAVEFORM,
          graphCaption = "Waveform: Out stays high whenever either A or B is high",
          futureUseTitle = "Multi-Trigger Reset",
          futureUseRecipe = "Combine a manual Reset Button and an auto-limit Gate using OR into a Counter's Rst node.",
        )

      ComponentType.NAND ->
        ManualEntry(
          type = type,
          formula = "Out = !(A && B) — FALSE only when both A and B are TRUE",
          computations =
            listOf(
              ComputationRow("A = 1, B = 1", "Out = FALSE"),
              ComputationRow("A = 1, B = 0", "Out = TRUE"),
              ComputationRow("A = 0, B = 0", "Out = TRUE"),
            ),
          graphKind = ManualGraphKind.LOGIC_WAVEFORM,
          graphCaption = "Waveform: Out drops low only during A & B simultaneous high",
          futureUseTitle = "Universal Gate Building Block",
          futureUseRecipe = "Any logic gate (NOT, AND, OR) can be built purely by chaining NAND gates together.",
        )

      ComponentType.NOR ->
        ManualEntry(
          type = type,
          formula = "Out = !(A || B) — TRUE only when both A and B are FALSE",
          computations =
            listOf(
              ComputationRow("A = 0, B = 0", "Out = TRUE"),
              ComputationRow("A = 1, B = 0", "Out = FALSE"),
              ComputationRow("A = 1, B = 1", "Out = FALSE"),
            ),
          graphKind = ManualGraphKind.LOGIC_WAVEFORM,
          graphCaption = "Waveform: Out is high only while both A and B remain low",
          futureUseTitle = "Idle State Detector",
          futureUseRecipe = "Connect two system status signals into NOR to light an IDLE Screen when both are off.",
        )

      ComponentType.NOT ->
        ManualEntry(
          type = type,
          formula = "Out = !In (inverts Bool signal)",
          computations =
            listOf(
              ComputationRow("In = TRUE", "Out = FALSE"),
              ComputationRow("In = FALSE", "Out = TRUE"),
            ),
          graphKind = ManualGraphKind.LOGIC_WAVEFORM,
          graphCaption = "Waveform: Out is the exact mirror opposite of In",
          futureUseTitle = "Active-Low Alarm",
          futureUseRecipe = "Invert a toggle Button or Equal Gate to trigger when a condition stops being true.",
        )

      ComponentType.XOR ->
        ManualEntry(
          type = type,
          formula = "Out = (A != B) — TRUE when A and B differ",
          computations =
            listOf(
              ComputationRow("A = 1, B = 0", "Out = TRUE"),
              ComputationRow("A = 0, B = 1", "Out = TRUE"),
              ComputationRow("A = 1, B = 1", "Out = FALSE"),
            ),
          graphKind = ManualGraphKind.LOGIC_WAVEFORM,
          graphCaption = "Waveform: Out goes high only when A and B are unequal",
          futureUseTitle = "2-Way Hallway Light Switch",
          futureUseRecipe = "Wire Dual Button (both Toggleable) into XOR -> Screen so flipping either switch flips the output.",
        )

      ComponentType.XNOR ->
        ManualEntry(
          type = type,
          formula = "Out = (A == B) — TRUE when A and B match",
          computations =
            listOf(
              ComputationRow("A = 1, B = 1", "Out = TRUE"),
              ComputationRow("A = 0, B = 0", "Out = TRUE"),
              ComputationRow("A = 1, B = 0", "Out = FALSE"),
            ),
          graphKind = ManualGraphKind.LOGIC_WAVEFORM,
          graphCaption = "Waveform: Out goes high whenever A and B are identical",
          futureUseTitle = "2-Bit Password Match",
          futureUseRecipe = "Compare two Toggle Buttons against a secret pattern using XNOR + AND.",
        )

      ComponentType.EQUAL ->
        ManualEntry(
          type = type,
          formula = "Out = (A == B) -> Bool (A or B uses configured constant if unwired)",
          computations =
            listOf(
              ComputationRow("A = 5, B = 5", "Out = TRUE"),
              ComputationRow("A = 5, B = 4", "Out = FALSE"),
              ComputationRow("Unwired B=7, A=7", "Out = TRUE"),
            ),
          graphKind = ManualGraphKind.THRESHOLD_COMPARE,
          graphCaption = "Comparison spike: TRUE only at A = B (shown for B = 3)",
          futureUseTitle = "Target Number Hit Detector",
          futureUseRecipe = "Configure Constant B = 5 inside Equal and wire Counter -> A to trigger an event at count 5.",
        )

      ComponentType.GREATER_THAN ->
        ManualEntry(
          type = type,
          formula = "Out = (A > B) -> Bool (supports constant A/B when unwired)",
          computations =
            listOf(
              ComputationRow("A = 6, B = 3", "Out = TRUE"),
              ComputationRow("A = 3, B = 3", "Out = FALSE"),
              ComputationRow("A = 1, B = 3", "Out = FALSE"),
            ),
          graphKind = ManualGraphKind.THRESHOLD_COMPARE,
          graphCaption = "Threshold region: TRUE strictly above B (shown for B = 3)",
          futureUseTitle = "Overflow Guard",
          futureUseRecipe = "Set B = 7 in Greater Than -> Signal Edge -> Counter Rst to reset whenever count exceeds 7.",
        )

      ComponentType.LESS_THAN ->
        ManualEntry(
          type = type,
          formula = "Out = (A < B) -> Bool (supports constant A/B when unwired)",
          computations =
            listOf(
              ComputationRow("A = 2, B = 5", "Out = TRUE"),
              ComputationRow("A = 5, B = 5", "Out = FALSE"),
              ComputationRow("A = 8, B = 5", "Out = FALSE"),
            ),
          graphKind = ManualGraphKind.THRESHOLD_COMPARE,
          graphCaption = "Threshold region: TRUE strictly below B (shown for B = 3)",
          futureUseTitle = "Low-Battery / Under-Limit Alert",
          futureUseRecipe = "Set B = 2 inside Less Than to turn on a warning Screen whenever a value drops below 2.",
        )

      ComponentType.GREATER_OR_EQUAL ->
        ManualEntry(
          type = type,
          formula = "Out = (A >= B) -> Bool (supports constant A/B when unwired)",
          computations =
            listOf(
              ComputationRow("A = 5, B = 5", "Out = TRUE"),
              ComputationRow("A = 8, B = 5", "Out = TRUE"),
              ComputationRow("A = 4, B = 5", "Out = FALSE"),
            ),
          graphKind = ManualGraphKind.THRESHOLD_COMPARE,
          graphCaption = "Threshold region: TRUE at and above B (shown for B = 3)",
          futureUseTitle = "Stage Unlock Gate",
          futureUseRecipe = "Set Constant B = 10 to unlock a downstream circuit once a Counter reaches 10 or more.",
        )

      ComponentType.LESS_OR_EQUAL ->
        ManualEntry(
          type = type,
          formula = "Out = (A <= B) -> Bool (supports constant A/B when unwired)",
          computations =
            listOf(
              ComputationRow("A = 3, B = 3", "Out = TRUE"),
              ComputationRow("A = 1, B = 3", "Out = TRUE"),
              ComputationRow("A = 4, B = 3", "Out = FALSE"),
            ),
          graphKind = ManualGraphKind.THRESHOLD_COMPARE,
          graphCaption = "Threshold region: TRUE at and below B (shown for B = 3)",
          futureUseTitle = "Safe Range Window",
          futureUseRecipe = "Combine Greater or Equal (B=2) and Less or Equal (B=6) with AND to detect range 2..6.",
        )

      ComponentType.BUTTON ->
        ManualEntry(
          type = type,
          formula = "Momentary: sends TRUE pulse (~400ms) per tap. Toggleable: latches ON/OFF.",
          computations =
            listOf(
              ComputationRow("Tap (Momentary)", "TRUE 400ms -> FALSE"),
              ComputationRow("Tap 1 (Toggleable)", "Latches TRUE (ON)"),
              ComputationRow("Tap 2 (Toggleable)", "Latches FALSE (OFF)"),
            ),
          graphKind = ManualGraphKind.LOGIC_WAVEFORM,
          graphCaption = "Waveform comparing brief Momentary pulse vs latched Toggle mode",
          futureUseTitle = "Manual Clock & Mode Switch",
          futureUseRecipe = "Use Momentary Buttons to step Counters, and Toggleable Buttons to enable/disable Gates.",
        )

      ComponentType.DUAL_BUTTON ->
        ManualEntry(
          type = type,
          formula = "Top/Left pad controls Out A; Bottom/Right pad controls Out B independently.",
          computations =
            listOf(
              ComputationRow("Tap Pad A", "Out A = TRUE, Out B unchanged"),
              ComputationRow("Tap Pad B", "Out B = TRUE, Out A unchanged"),
              ComputationRow("Independent Config", "A & B each toggle or pulse"),
            ),
          graphKind = ManualGraphKind.LOGIC_WAVEFORM,
          graphCaption = "Dual independent channels A and B firing on their own taps",
          futureUseTitle = "Compact X/Y Controller",
          futureUseRecipe = "Wire A -> Counter X and B -> Counter Y to steer an 8x8 Screen pixel cursor from one 2x2 tile.",
        )

      ComponentType.SIGNAL_EDGE ->
        ManualEntry(
          type = type,
          formula = "Detects False -> True transition on In and emits a single clean TRUE pulse.",
          computations =
            listOf(
              ComputationRow("In: FALSE -> TRUE", "Out emits 1 pulse (TRUE)"),
              ComputationRow("In stays TRUE", "Out returns to FALSE"),
              ComputationRow("In: FALSE -> TRUE again", "Out emits 1 new pulse"),
            ),
          graphKind = ManualGraphKind.LOGIC_WAVEFORM,
          graphCaption = "Waveform: long sustained In signal narrowed into a sharp single pulse",
          futureUseTitle = "Continuous-to-Step Converter",
          futureUseRecipe = "Place Signal Edge between a Toggle Button (or Greater Than Gate) and a Counter's +1 input.",
        )
    }
}
