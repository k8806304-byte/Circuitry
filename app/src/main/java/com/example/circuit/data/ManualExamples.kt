package com.example.circuit.data

import com.example.circuit.model.ComponentType

data class ComputationRow(
  val inputs: String,
  val output: String,
)

data class ShortenedIoEntry(
  val symbol: String,
  val meaning: String,
  val detail: String,
  val example: String,
)

data class ManualEntry(
  val type: ComponentType,
  val explanation: String,
  val formula: String,
  val computations: List<ComputationRow>,
  val futureUseTitle: String,
  val futureUseRecipe: String,
)

object ManualRepository {

  val shortenedIoGlossary: List<ShortenedIoEntry> =
    listOf(
      ShortenedIoEntry(
        symbol = "Str",
        meaning = "String (Amber)",
        detail = "Amber text sequence signal used by String components and Universal ports.",
        example = "\"Hello\"",
      ),
      ShortenedIoEntry(
        symbol = "Num",
        meaning = "Number",
        detail = "Numeric signal (whole integer or decimal) used by Math, Indexes, and X/Y plots.",
        example = "42 / -3.5",
      ),
      ShortenedIoEntry(
        symbol = "A / B",
        meaning = "Placeholder",
        detail = "Primary (A) and secondary (B) placeholder input nodes inside Math, Gates, and String blocks.",
        example = "A + B = Out",
      ),
      ShortenedIoEntry(
        symbol = "Bool",
        meaning = "True or False",
        detail = "Binary logic signal (TRUE / FALSE) used by Gates, Buttons, Reset, and Mux Action.",
        example = "TRUE / FALSE",
      ),
      ShortenedIoEntry(
        symbol = "Uni",
        meaning = "Universal",
        detail = "Multi-type port that accepts or passes Bool, Number, String, Vector2, RGB, or Hex values.",
        example = "Screen In / Mux Out / Mem",
      ),
      ShortenedIoEntry(
        symbol = "Srcstr",
        meaning = "Source String",
        detail = "The main base String to be modified or transformed by advanced String components.",
        example = "Srcstr = \"helo\"",
      ),
      ShortenedIoEntry(
        symbol = "Ind",
        meaning = "Index",
        detail = "1-based character position (Ind, Ind1, Ind2) inside a String or slice range.",
        example = "Ind1 = 2, Ind2 = 4",
      ),
      ShortenedIoEntry(
        symbol = "Vec2",
        meaning = "Vector2",
        detail = "(X, Y) coordinate pair signal carrying detailed decimals from Sensors and Vector2 blocks.",
        example = "(2.438, -1.813)",
      ),
      ShortenedIoEntry(
        symbol = "Rgb",
        meaning = "RGB Color (Rainbow)",
        detail = "Rainbow 3-channel color signal (0–255 each) accepted by Screens, 8x8 Displays, Lamps, and HEX Encoder.",
        example = "RGB(56, 189, 248)",
      ),
      ShortenedIoEntry(
        symbol = "Hx",
        meaning = "Hex Color (Orange)",
        detail = "Orange #RRGGBB color signal accepted together with Rgb on Display and Lamp color inputs.",
        example = "#FF5500",
      ),
      ShortenedIoEntry(
        symbol = "Veh",
        meaning = "Vehicle Connection (Grayed)",
        detail = "Shows no regular wires or canvas wire previews; instead the node is grayed out and binds through the Connections menu between Build and Logics.",
        example = "Grayed Node -> Connections",
      ),
    )

  fun getEntry(type: ComponentType): ManualEntry =
    when (type) {
      ComponentType.SCREEN ->
        ManualEntry(
          type = type,
          explanation = "Shows any wired Universal signal (or custom text when unwired). Its Rgb/Hx node accepts BOTH Orange Hex Color and Rainbow RGB signals to tint the displayed text.",
          formula = "Text = In | Color = Rgb/Hx (if wired)",
          computations =
            listOf(
              ComputationRow("In = TRUE, Hx = #FF5252", "Displays red TRUE"),
              ComputationRow("In = 42.5, Rgb = (56,189,248)", "Displays cyan 42.5"),
              ComputationRow("In unwired, Custom=\"OK\", Hx=#38BDF8", "Displays cyan OK"),
            ),
          futureUseTitle = "Color-Coded Status Display",
          futureUseRecipe = "Drive Rgb/Hx directly from RGB Source, Constant RGB/Hex, or HEX Encoder to tint status readouts.",
        )

      ComponentType.SCREEN_UI ->
        ManualEntry(
          type = type,
          explanation = "Live HUD readout placed directly onto the Grounds screen overlay. Accepts any Universal value and tints its card with the Rgb/Hx input (or its configured default Hex color).",
          formula = "HUD Text = Val | Card Accent = Rgb/Hx (or Default Hex)",
          computations =
            listOf(
              ComputationRow("Val = 42.5, Hx = #38BDF8", "HUD displays cyan 42.5"),
              ComputationRow("Val = TRUE, Rgb = (0,230,118)", "HUD displays green TRUE"),
              ComputationRow("Val unwired", "HUD displays -- in default Hex"),
            ),
          futureUseTitle = "Live Vehicle Telemetry HUD",
          futureUseRecipe = "Feed Angle Sensor or Weight Sensor through Source In/Out into Screen UI to read vehicle stats live while driving.",
        )

      ComponentType.SCREEN_8X8 ->
        ManualEntry(
          type = type,
          explanation = "Lights pixels on an 8x, 16x, 32x, or 64x matrix. Toggle 'Vector2 Input' in Config to combine X & Y into a single Vector2 node. Its Rgb/Hx input accepts BOTH RGB and Hex Color.",
          formula = "Pixel(floor(X), floor(Y)) tinted by Rgb/Hx",
          computations =
            listOf(
              ComputationRow("Res = 8x, X = 0, Y = 0, Hx = #FF9100", "Lights orange pixel (0,0)"),
              ComputationRow("Vector2 Input = TRUE, Vec = (4, 5), Rgb = (0,230,118)", "Lights green pixel (4,5)"),
              ComputationRow("Res = 64x, X = 63, Y = 63", "Lights bottom-right corner (63,63)"),
            ),
          futureUseTitle = "One-Wire Vector2 Color Plotter",
          futureUseRecipe = "Enable Vector2 Input and wire Vector2 Combiner or Touchscreen -> Vec plus RGB Source -> Rgb/Hx.",
        )

      ComponentType.LAMP ->
        ManualEntry(
          type = type,
          explanation = "Illuminating indicator lamp with two inputs: Bool to turn ON/OFF and Rgb/Hx Color (accepts both Rainbow RGB and Orange Hex) to set glow color (falls back to configured default Hex).",
          formula = "Lit = Bool | Color = Rgb/Hx (or Default Hex)",
          computations =
            listOf(
              ComputationRow("Bool = TRUE, Hx = #00E676", "Lamp glows bright green"),
              ComputationRow("Bool = TRUE, Rgb = (255, 85, 0)", "Lamp glows #FF5500"),
              ComputationRow("Bool = FALSE", "Lamp stays OFF (dimmed)"),
            ),
          futureUseTitle = "Custom Color Alert Indicator",
          futureUseRecipe = "Connect RGB Source -> Rgb/Hx directly (or via HEX Encoder) and a Logic Gate -> Bool.",
        )

      ComponentType.ADD ->
        ManualEntry(
          type = type,
          explanation = "Adds two Number inputs A and B together. Unwired inputs use their configured internal constants.",
          formula = "Out = A + B",
          computations =
            listOf(
              ComputationRow("A = 4, B = 3", "Out = 7"),
              ComputationRow("A = -2, B = 5", "Out = 3"),
              ComputationRow("A = 10, B = 0.5", "Out = 10.5"),
            ),
          futureUseTitle = "Score Offset",
          futureUseRecipe = "Configure Constant B = 10 inside Add to shift a Counter output from 0..7 up to 10..17.",
        )

      ComponentType.SUBTRACT ->
        ManualEntry(
          type = type,
          explanation = "Subtracts input B from input A, where B acts as the subtrahend (-B).",
          formula = "Out = A - B",
          computations =
            listOf(
              ComputationRow("A = 9, -B = 4", "Out = 5"),
              ComputationRow("A = 3, -B = 7", "Out = -4"),
              ComputationRow("A = 5, -B = -2", "Out = 7"),
            ),
          futureUseTitle = "Countdown Timer",
          futureUseRecipe = "Set Constant A = 10 and wire a Counter into -B to count down from 10 to 0.",
        )

      ComponentType.DIVIDE ->
        ManualEntry(
          type = type,
          explanation = "Divides A by B. Safely outputs 0 with an ERR indicator if B equals 0.",
          formula = "Out = A ÷ B (ERR if B = 0)",
          computations =
            listOf(
              ComputationRow("A = 12, ÷B = 4", "Out = 3"),
              ComputationRow("A = 7, ÷B = 2", "Out = 3.5"),
              ComputationRow("A = 5, ÷B = 0", "Out = 0 (ERR)"),
            ),
          futureUseTitle = "2D Grid Row Wrapping",
          futureUseRecipe = "Wire Counter -> Divide (B=8) -> Floor to compute the Y row index for an 8x8 Screen scan.",
        )

      ComponentType.MULTIPLY ->
        ManualEntry(
          type = type,
          explanation = "Multiplies Number A by Number B.",
          formula = "Out = A × B",
          computations =
            listOf(
              ComputationRow("A = 3, ×B = 4", "Out = 12"),
              ComputationRow("A = -2, ×B = 5", "Out = -10"),
              ComputationRow("A = 6, ×B = 0", "Out = 0"),
            ),
          futureUseTitle = "Step Scaling",
          futureUseRecipe = "Multiply a Counter by 2 or -1 to drive mirrored coordinates on two 8x8 Screens.",
        )

      ComponentType.MODULO ->
        ManualEntry(
          type = type,
          explanation = "Computes the remainder after dividing A by B. Useful for cyclic wrapping.",
          formula = "Out = A % B",
          computations =
            listOf(
              ComputationRow("A = 7, %B = 3", "Out = 1"),
              ComputationRow("A = 8, %B = 8", "Out = 0"),
              ComputationRow("A = 15, %B = 4", "Out = 3"),
            ),
          futureUseTitle = "Automatic 0..7 Screen Wrap",
          futureUseRecipe = "Wire Counter -> Modulo (B = 8) -> 8x8 Screen X so pixel X wraps back to 0 seamlessly after 7.",
        )

      ComponentType.POWER ->
        ManualEntry(
          type = type,
          explanation = "Raises base A to the exponent B.",
          formula = "Out = A ^ B",
          computations =
            listOf(
              ComputationRow("A = 2, ^B = 3", "Out = 8"),
              ComputationRow("A = 5, ^B = 2", "Out = 25"),
              ComputationRow("A = 9, ^B = 0.5", "Out = 3"),
            ),
          futureUseTitle = "Binary Bit Weights",
          futureUseRecipe = "Set Constant A = 2 and feed a Counter (0, 1, 2, 3) into ^B to generate powers of 2: 1, 2, 4, 8.",
        )

      ComponentType.ABSOLUTE ->
        ManualEntry(
          type = type,
          explanation = "Removes any negative sign from a Number, keeping its positive magnitude.",
          formula = "Out = |In|",
          computations =
            listOf(
              ComputationRow("In = -6", "Out = 6"),
              ComputationRow("In = 4.5", "Out = 4.5"),
              ComputationRow("In = 0", "Out = 0"),
            ),
          futureUseTitle = "Distance Between Two Counters",
          futureUseRecipe = "Wire (Counter A - Counter B) -> Absolute -> Less Than (B = 2) to detect proximity.",
        )

      ComponentType.NEGATE ->
        ManualEntry(
          type = type,
          explanation = "Flips the sign of a Number: positive becomes negative, and negative becomes positive.",
          formula = "Out = -In",
          computations =
            listOf(
              ComputationRow("In = 5", "Out = -5"),
              ComputationRow("In = -3.2", "Out = 3.2"),
              ComputationRow("In = 0", "Out = 0"),
            ),
          futureUseTitle = "Reverse Direction Control",
          futureUseRecipe = "Negate a positive offset when toggling direction so an Add block acts as subtraction.",
        )

      ComponentType.COUNTER ->
        ManualEntry(
          type = type,
          explanation = "Adds configured Step every time +1 rises from False to True. When Rst triggers, resets back to your configured Default Value.",
          formula = "+1 rising -> Out += Step | Rst -> Out = Default",
          computations =
            listOf(
              ComputationRow("+1 pulse (Step=1, Def=0)", "0 -> 1 -> 2"),
              ComputationRow("+1 pulse (Step=5, Def=0)", "0 -> 5 -> 10"),
              ComputationRow("Rst = TRUE (Default=1)", "Resets Out to 1"),
            ),
          futureUseTitle = "1-Based Index Stepper",
          futureUseRecipe = "Set Counter Default = 1 so resetting starts at 1, ideal for driving String Split/Substring indexes.",
        )

      ComponentType.ROUND ->
        ManualEntry(
          type = type,
          explanation = "Rounds a Number to the nearest whole value or configured decimal places (0..3).",
          formula = "Out = round(In)",
          computations =
            listOf(
              ComputationRow("In = 3.6 (dec=0)", "Out = 4"),
              ComputationRow("In = 3.4 (dec=0)", "Out = 3"),
              ComputationRow("In = 3.14159 (dec=3)", "Out = 3.142"),
            ),
          futureUseTitle = "Clean Readouts After Division",
          futureUseRecipe = "Place Round after Division before sending values to Screen or Numeral Gates.",
        )

      ComponentType.FLOOR ->
        ManualEntry(
          type = type,
          explanation = "Always rounds down to the greatest whole integer less than or equal to the input.",
          formula = "Out = floor(In)",
          computations =
            listOf(
              ComputationRow("In = 3.9", "Out = 3"),
              ComputationRow("In = 2.0", "Out = 2"),
              ComputationRow("In = -1.2", "Out = -2"),
            ),
          futureUseTitle = "Integer Grid Indexing",
          futureUseRecipe = "Floor fractional math coordinates before routing into 8x8 Screen X/Y.",
        )

      ComponentType.CEILING ->
        ManualEntry(
          type = type,
          explanation = "Always rounds up to the smallest whole integer greater than or equal to the input.",
          formula = "Out = ceil(In)",
          computations =
            listOf(
              ComputationRow("In = 3.1", "Out = 4"),
              ComputationRow("In = 2.0", "Out = 2"),
              ComputationRow("In = -1.8", "Out = -1"),
            ),
          futureUseTitle = "Minimum Batch Calculator",
          futureUseRecipe = "Divide item count by container size and pass through Ceiling to find required batches.",
        )

      ComponentType.MIN ->
        ManualEntry(
          type = type,
          explanation = "Compares Numbers A and B and outputs whichever one is smaller.",
          formula = "Out = min(A, B)",
          computations =
            listOf(
              ComputationRow("A = 4, B = 9", "Out = 4"),
              ComputationRow("A = 12, B = 7", "Out = 7"),
              ComputationRow("A = -3, B = 0", "Out = -3"),
            ),
          futureUseTitle = "Upper Bound Clamper (0..7)",
          futureUseRecipe = "Set Constant B = 7 inside Min so an 8x8 Screen X/Y coordinate never exceeds pixel 7.",
        )

      ComponentType.MAX ->
        ManualEntry(
          type = type,
          explanation = "Compares Numbers A and B and outputs whichever one is larger.",
          formula = "Out = max(A, B)",
          computations =
            listOf(
              ComputationRow("A = 4, B = 9", "Out = 9"),
              ComputationRow("A = -5, B = 0", "Out = 0"),
              ComputationRow("A = 6, B = 6", "Out = 6"),
            ),
          futureUseTitle = "Lower Bound Clamper (>= 0)",
          futureUseRecipe = "Set Constant B = 0 inside Max to keep subtracted values clamped at 0 or above.",
        )

      ComponentType.AND ->
        ManualEntry(
          type = type,
          explanation = "Outputs TRUE only when both Bool inputs A and B are TRUE at the same time.",
          formula = "Out = A && B",
          computations =
            listOf(
              ComputationRow("A = TRUE, B = TRUE", "Out = TRUE"),
              ComputationRow("A = TRUE, B = FALSE", "Out = FALSE"),
              ComputationRow("A = FALSE, B = FALSE", "Out = FALSE"),
            ),
          futureUseTitle = "Two-Key Safety Lock",
          futureUseRecipe = "Wire Dual Button (A, B) into AND so an action fires only when both switches are active.",
        )

      ComponentType.OR ->
        ManualEntry(
          type = type,
          explanation = "Outputs TRUE whenever A is TRUE, B is TRUE, or both are TRUE.",
          formula = "Out = A || B",
          computations =
            listOf(
              ComputationRow("A = FALSE, B = FALSE", "Out = FALSE"),
              ComputationRow("A = TRUE, B = FALSE", "Out = TRUE"),
              ComputationRow("A = TRUE, B = TRUE", "Out = TRUE"),
            ),
          futureUseTitle = "Multi-Trigger Reset",
          futureUseRecipe = "Combine a manual Reset Button and an auto-limit Gate using OR into a Counter's Rst node.",
        )

      ComponentType.NAND ->
        ManualEntry(
          type = type,
          explanation = "Opposite of AND: outputs FALSE only when both A and B are TRUE.",
          formula = "Out = !(A && B)",
          computations =
            listOf(
              ComputationRow("A = TRUE, B = TRUE", "Out = FALSE"),
              ComputationRow("A = TRUE, B = FALSE", "Out = TRUE"),
              ComputationRow("A = FALSE, B = FALSE", "Out = TRUE"),
            ),
          futureUseTitle = "Universal Gate Building Block",
          futureUseRecipe = "Any logic gate (NOT, AND, OR) can be built purely by chaining NAND gates together.",
        )

      ComponentType.NOR ->
        ManualEntry(
          type = type,
          explanation = "Opposite of OR: outputs TRUE only while both A and B are FALSE.",
          formula = "Out = !(A || B)",
          computations =
            listOf(
              ComputationRow("A = FALSE, B = FALSE", "Out = TRUE"),
              ComputationRow("A = TRUE, B = FALSE", "Out = FALSE"),
              ComputationRow("A = TRUE, B = TRUE", "Out = FALSE"),
            ),
          futureUseTitle = "Idle State Detector",
          futureUseRecipe = "Connect two status signals into NOR to light an IDLE Screen when both are off.",
        )

      ComponentType.NOT ->
        ManualEntry(
          type = type,
          explanation = "Flips a Bool signal: TRUE becomes FALSE, and FALSE becomes TRUE.",
          formula = "Out = !In",
          computations =
            listOf(
              ComputationRow("In = TRUE", "Out = FALSE"),
              ComputationRow("In = FALSE", "Out = TRUE"),
            ),
          futureUseTitle = "Active-Low Alarm",
          futureUseRecipe = "Invert a toggle Button or Equal Gate to trigger when a condition stops being true.",
        )

      ComponentType.XOR ->
        ManualEntry(
          type = type,
          explanation = "Exclusive OR: outputs TRUE only when inputs A and B are different.",
          formula = "Out = (A != B)",
          computations =
            listOf(
              ComputationRow("A = TRUE, B = FALSE", "Out = TRUE"),
              ComputationRow("A = FALSE, B = TRUE", "Out = TRUE"),
              ComputationRow("A = TRUE, B = TRUE", "Out = FALSE"),
            ),
          futureUseTitle = "2-Way Light Switch",
          futureUseRecipe = "Wire Dual Button (both Toggleable) into XOR -> Screen so flipping either switch flips the output.",
        )

      ComponentType.XNOR ->
        ManualEntry(
          type = type,
          explanation = "Outputs TRUE whenever Bool inputs A and B match each other.",
          formula = "Out = (A == B)",
          computations =
            listOf(
              ComputationRow("A = TRUE, B = TRUE", "Out = TRUE"),
              ComputationRow("A = FALSE, B = FALSE", "Out = TRUE"),
              ComputationRow("A = TRUE, B = FALSE", "Out = FALSE"),
            ),
          futureUseTitle = "2-Bit Password Match",
          futureUseRecipe = "Compare two Toggle Buttons against a secret pattern using XNOR + AND.",
        )

      ComponentType.MUX ->
        ManualEntry(
          type = type,
          explanation = "Multiplexer with two Universal inputs (True and False) and one Bool selector (Action). Outputs True input when Action is TRUE, or False input when Action is FALSE.",
          formula = "Out = Action ? True : False",
          computations =
            listOf(
              ComputationRow("True=42, False=0, Action=TRUE", "Out = 42"),
              ComputationRow("True=\"A\", False=\"B\", Action=FALSE", "Out = \"B\""),
              ComputationRow("True=Unwired, Action=TRUE", "Out = -- (Undefined)"),
            ),
          futureUseTitle = "Conditional Data Router",
          futureUseRecipe = "Wire two Constants (e.g. \"PASS\" and \"DENY\") into True/False and a Compare gate into Action -> Screen.",
        )

      ComponentType.MUX_4 ->
        ManualEntry(
          type = type,
          explanation = "4-to-1 Universal Multiplexer controlled by a Number Action input (or configured fallback), clamped cleanly between channels 1 and 4.",
          formula = "Out = In[clamp(round(Act), 1..4)]",
          computations =
            listOf(
              ComputationRow("In1=10, In2=20, Act=2", "Out = 20"),
              ComputationRow("In1=\"A\", In4=\"D\", Act=9 (clamped)", "Out = \"D\""),
              ComputationRow("In1=TRUE, Act=0 (clamped)", "Out = TRUE"),
            ),
          futureUseTitle = "4-Stage Menu / Mode Switcher",
          futureUseRecipe = "Wire a Counter (1..4) into Act and 4 Constants into In1..In4 to cycle messages or speed presets on a Screen.",
        )

      ComponentType.MUX_6 ->
        ManualEntry(
          type = type,
          explanation = "6-to-1 Universal Multiplexer controlled by a Number Action input (or configured fallback), clamped between channels 1 and 6.",
          formula = "Out = In[clamp(round(Act), 1..6)]",
          computations =
            listOf(
              ComputationRow("In1..In6 set, Act=5", "Out = In5"),
              ComputationRow("Act=-2 (clamped to 1)", "Out = In1"),
              ComputationRow("Act=99 (clamped to 6)", "Out = In6"),
            ),
          futureUseTitle = "6-Channel Telemetry Selector",
          futureUseRecipe = "Route 6 sensor or string feeds into Mux 6:1 and step Act with a Counter to display one feed at a time on a Screen.",
        )

      ComponentType.EQUAL ->
        ManualEntry(
          type = type,
          explanation = "Checks if Number A equals Number B and outputs a Bool result.",
          formula = "Out = (A == B) -> Bool",
          computations =
            listOf(
              ComputationRow("A = 5, B = 5", "Out = TRUE"),
              ComputationRow("A = 5, B = 4", "Out = FALSE"),
              ComputationRow("A = 7, Const B = 7", "Out = TRUE"),
            ),
          futureUseTitle = "Target Hit Detector",
          futureUseRecipe = "Configure Constant B = 5 inside Equal and wire Counter -> A to trigger an event at count 5.",
        )

      ComponentType.GREATER_THAN ->
        ManualEntry(
          type = type,
          explanation = "Outputs TRUE when Number A is strictly greater than Number B.",
          formula = "Out = (A > B) -> Bool",
          computations =
            listOf(
              ComputationRow("A = 6, B = 3", "Out = TRUE"),
              ComputationRow("A = 3, B = 3", "Out = FALSE"),
              ComputationRow("A = 1, B = 3", "Out = FALSE"),
            ),
          futureUseTitle = "Overflow Guard",
          futureUseRecipe = "Set B = 7 in Greater Than -> Signal Edge -> Counter Rst to reset whenever count exceeds 7.",
        )

      ComponentType.LESS_THAN ->
        ManualEntry(
          type = type,
          explanation = "Outputs TRUE when Number A is strictly less than Number B.",
          formula = "Out = (A < B) -> Bool",
          computations =
            listOf(
              ComputationRow("A = 2, B = 5", "Out = TRUE"),
              ComputationRow("A = 5, B = 5", "Out = FALSE"),
              ComputationRow("A = 8, B = 5", "Out = FALSE"),
            ),
          futureUseTitle = "Under-Limit Alert",
          futureUseRecipe = "Set B = 2 inside Less Than to turn on a warning Screen whenever a value drops below 2.",
        )

      ComponentType.GREATER_OR_EQUAL ->
        ManualEntry(
          type = type,
          explanation = "Outputs TRUE when Number A is greater than or equal to Number B.",
          formula = "Out = (A >= B) -> Bool",
          computations =
            listOf(
              ComputationRow("A = 5, B = 5", "Out = TRUE"),
              ComputationRow("A = 8, B = 5", "Out = TRUE"),
              ComputationRow("A = 4, B = 5", "Out = FALSE"),
            ),
          futureUseTitle = "Stage Unlock Gate",
          futureUseRecipe = "Set Constant B = 10 to unlock a downstream circuit once a Counter reaches 10 or more.",
        )

      ComponentType.LESS_OR_EQUAL ->
        ManualEntry(
          type = type,
          explanation = "Outputs TRUE when Number A is less than or equal to Number B.",
          formula = "Out = (A <= B) -> Bool",
          computations =
            listOf(
              ComputationRow("A = 3, B = 3", "Out = TRUE"),
              ComputationRow("A = 1, B = 3", "Out = TRUE"),
              ComputationRow("A = 4, B = 3", "Out = FALSE"),
            ),
          futureUseTitle = "Safe Range Window",
          futureUseRecipe = "Combine Greater or Equal (B=2) and Less or Equal (B=6) with AND to detect range 2..6.",
        )

      ComponentType.CLAMP ->
        ManualEntry(
          type = type,
          explanation = "Restricts a Number value to stay within the inclusive range defined by Min and Max. Automatically orders bounds if Min > Max.",
          formula = "Out = clamp(Val, min(Min, Max), max(Min, Max))",
          computations =
            listOf(
              ComputationRow("Val = 120, Min = -50, Max = 50", "Out = 50"),
              ComputationRow("Val = -85, Min = -50, Max = 50", "Out = -50"),
              ComputationRow("Val = 12.345, Min = 0, Max = 20", "Out = 12.345"),
            ),
          futureUseTitle = "Wheel Torque & Speed Limiter",
          futureUseRecipe = "Pass throttle math through Clamp before Source Output to keep wheel speed or torque within safe driving limits.",
        )

      ComponentType.BUTTON ->
        ManualEntry(
          type = type,
          explanation = "Interactive Bool emitter. Sends a brief 400ms pulse by default, or latches ON/OFF when Toggleable is enabled.",
          formula = "Tap -> Pulse (400ms) or Toggle (ON/OFF)",
          computations =
            listOf(
              ComputationRow("Tap (Momentary)", "TRUE 400ms -> FALSE"),
              ComputationRow("Tap 1 (Toggleable)", "Latches TRUE (ON)"),
              ComputationRow("Tap 2 (Toggleable)", "Latches FALSE (OFF)"),
            ),
          futureUseTitle = "Manual Clock & Mode Switch",
          futureUseRecipe = "Use Momentary Buttons to step Counters or save Memory, and Toggleable Buttons for switches.",
        )

      ComponentType.DUAL_BUTTON ->
        ManualEntry(
          type = type,
          explanation = "Compact two-in-one Bool control with independent pads A and B. Each pad can be configured as pulse or toggle.",
          formula = "Pad A -> Out A | Pad B -> Out B",
          computations =
            listOf(
              ComputationRow("Tap Pad A", "Out A = TRUE, Out B unchanged"),
              ComputationRow("Tap Pad B", "Out B = TRUE, Out A unchanged"),
              ComputationRow("Independent Config", "A & B toggle or pulse separately"),
            ),
          futureUseTitle = "Compact X/Y Controller",
          futureUseRecipe = "Wire A -> Counter X and B -> Counter Y to steer an 8x8 Screen pixel cursor from one tile.",
        )

      ComponentType.SIGNAL_EDGE ->
        ManualEntry(
          type = type,
          explanation = "Detects when a Bool input changes from FALSE to TRUE and converts it into a single brief TRUE pulse.",
          formula = "In: FALSE -> TRUE => single pulse",
          computations =
            listOf(
              ComputationRow("In: FALSE -> TRUE", "Out emits 1 pulse (TRUE)"),
              ComputationRow("In stays TRUE", "Out returns to FALSE"),
              ComputationRow("In: FALSE -> TRUE again", "Out emits 1 new pulse"),
            ),
          futureUseTitle = "Continuous-to-Step Converter",
          futureUseRecipe = "Place Signal Edge between a Toggle Button (or Gate) and a Counter's +1 or Memory's Sav input.",
        )

      ComponentType.CONSTANT ->
        ManualEntry(
          type = type,
          explanation = "Universal signal source that can connect to ANY input. Configure it as Number, String, Bool, Vector2, RGB, Hex Color, or Undefined.",
          formula = "Out = Configured Num / Str / Bool / Vec2 / RGB / Hex / Undef",
          computations =
            listOf(
              ComputationRow("Mode = Number (42)", "Out = 42 (Universal)"),
              ComputationRow("Mode = String (\"Hi\")", "Out = \"Hi\" (Universal)"),
              ComputationRow("Mode = Bool (TRUE)", "Out = TRUE (Universal)"),
              ComputationRow("Mode = Vector2 (3, 4)", "Out = (3, 4) (Universal)"),
              ComputationRow("Mode = RGB (56, 189, 248)", "Out = RGB(56,189,248) (Universal)"),
              ComputationRow("Mode = Hex Color (#FF5500)", "Out = #FF5500 (Universal)"),
            ),
          futureUseTitle = "Universal Preset Source",
          futureUseRecipe = "Feed Constant RGB/Hex into Lamp or 8x8 Display, Vector2 into Distance, or String into 8-Bit Memory.",
        )

      ComponentType.STRING_CONCAT ->
        ManualEntry(
          type = type,
          explanation = "Joins String A and String +B together in order, placing B right at the end of A.",
          formula = "Out = A + B",
          computations =
            listOf(
              ComputationRow("A = \"Hello\", +B = \"!\"", "Out = \"Hello!\""),
              ComputationRow("A = \"AB\", +B = \"CD\"", "Out = \"ABCD\""),
              ComputationRow("A = \"Hi\", +B = \"\"", "Out = \"Hi\""),
            ),
          futureUseTitle = "Dynamic Message Builder",
          futureUseRecipe = "Combine two Constant strings or Split/Substring slices into a single Screen readout.",
        )

      ComponentType.STRING_COMPARE_BOOL ->
        ManualEntry(
          type = type,
          explanation = "Checks whether String A and String B match exactly, outputting a Bool TRUE or FALSE.",
          formula = "Out = (A == B) -> Bool",
          computations =
            listOf(
              ComputationRow("A = \"KEY\", B = \"KEY\"", "Out = TRUE"),
              ComputationRow("A = \"KEY\", B = \"key\"", "Out = FALSE"),
              ComputationRow("A = \"ABC\", B = \"XYZ\"", "Out = FALSE"),
            ),
          futureUseTitle = "Text Password Lock",
          futureUseRecipe = "Compare a user input or Memory string against a Constant passcode to unlock a gate.",
        )

      ComponentType.STRING_COMPARE_STR ->
        ManualEntry(
          type = type,
          explanation = "Compares String A and String B. If they match, it lets the matching String pass through to Out.",
          formula = "If A == B -> Out = A (else Unconnected)",
          computations =
            listOf(
              ComputationRow("A = \"PASS\", B = \"PASS\"", "Out = \"PASS\""),
              ComputationRow("A = \"PASS\", B = \"FAIL\"", "Out = -- (blocked)"),
              ComputationRow("A = \"OK\", B = \"OK\"", "Out = \"OK\""),
            ),
          futureUseTitle = "Verified String Filter",
          futureUseRecipe = "Gate a string pipeline so downstream displays only receive verified text.",
        )

      ComponentType.STRING_LENGTH ->
        ManualEntry(
          type = type,
          explanation = "Counts how many characters (indexes) are inside String A and outputs the count as a Number.",
          formula = "Out = length(A) -> Number",
          computations =
            listOf(
              ComputationRow("A = \"Hello\"", "Out = 5"),
              ComputationRow("A = \"AI\"", "Out = 2"),
              ComputationRow("A = \"\"", "Out = 0"),
            ),
          futureUseTitle = "Auto End-Index Controller",
          futureUseRecipe = "Wire Length -> Equal or Substring ind2 to dynamically match the end of any string.",
        )

      ComponentType.STRING_REVERSE ->
        ManualEntry(
          type = type,
          explanation = "Flips the character order of String A from back to front.",
          formula = "Out = reverse(A)",
          computations =
            listOf(
              ComputationRow("A = \"ABC\"", "Out = \"CBA\""),
              ComputationRow("A = \"Hello\"", "Out = \"olleH\""),
              ComputationRow("A = \"1234\"", "Out = \"4321\""),
            ),
          futureUseTitle = "Palindrome Checker",
          futureUseRecipe = "Wire String -> Reverse -> Compare(Bool) against the original string to detect palindromes.",
        )

      ComponentType.STRING_SPLIT ->
        ManualEntry(
          type = type,
          explanation = "Extracts the single character at 1-based position Ind from String Str.",
          formula = "Out = Str[Ind] (1-based index)",
          computations =
            listOf(
              ComputationRow("Str = \"Hello\", Ind = 1", "Out = \"H\""),
              ComputationRow("Str = \"Hello\", Ind = 3", "Out = \"l\""),
              ComputationRow("Str = \"Hello\", Ind = 5", "Out = \"o\""),
              ComputationRow("Str = \"Hello\", Ind = 9", "Out = \"\""),
            ),
          futureUseTitle = "Scrolling Marquee Ticker",
          futureUseRecipe = "Feed a 1..Length Counter into Split Ind to step through a message one letter at a time.",
        )

      ComponentType.STRING_SUBSTRING ->
        ManualEntry(
          type = type,
          explanation = "Slices the characters from 1-based start index ind1 through end index ind2 (inclusive) out of String Str.",
          formula = "Out = Str[ind1 .. ind2] (1-based)",
          computations =
            listOf(
              ComputationRow("Str=\"Hello\" (12345), ind1=3, ind2=5", "Out = \"llo\""),
              ComputationRow("Str=\"Hello\", ind1=1, ind2=2", "Out = \"He\""),
              ComputationRow("Str=\"Hello\", ind1=2, ind2=4", "Out = \"ell\""),
            ),
          futureUseTitle = "Text Window Extractor",
          futureUseRecipe = "Wire Counter -> ind1 and Counter+2 -> ind2 to slide a 3-letter window across any text.",
        )

      ComponentType.STRING_LOWERCASE ->
        ManualEntry(
          type = type,
          explanation = "Converts all uppercase letters in String Str into lowercase.",
          formula = "Out = lowercase(Str)",
          computations =
            listOf(
              ComputationRow("Str = \"HELLO\"", "Out = \"hello\""),
              ComputationRow("Str = \"CircuitRy\"", "Out = \"circuitry\""),
              ComputationRow("Str = \"abc123\"", "Out = \"abc123\""),
            ),
          futureUseTitle = "Case-Insensitive Matching",
          futureUseRecipe = "Pass both user text and target text through Lowercase before Compare(Bool) so case differences don't fail.",
        )

      ComponentType.STRING_UPPERCASE ->
        ManualEntry(
          type = type,
          explanation = "Converts all lowercase letters in String Str into UPPERCASE.",
          formula = "Out = UPPERCASE(Str)",
          computations =
            listOf(
              ComputationRow("Str = \"hello\"", "Out = \"HELLO\""),
              ComputationRow("Str = \"Status: ok\"", "Out = \"STATUS: OK\""),
              ComputationRow("Str = \"ABC\"", "Out = \"ABC\""),
            ),
          futureUseTitle = "Alert Banner Formatting",
          futureUseRecipe = "Route status strings through Uppercase before displaying them on a Screen or concatenating labels.",
        )

      ComponentType.STRING_INSERT ->
        ManualEntry(
          type = type,
          explanation = "Inserts String Str directly into Source String (Srcstr) in between 1-based indexes Ind1 and Ind2 without altering letter case.",
          formula = "Out = Srcstr added with Str between Ind1 and Ind2",
          computations =
            listOf(
              ComputationRow("Srcstr=\"helo\" (1234), Ind1=2, Ind2=4, Str=\"l\"", "Out = \"hello\""),
              ComputationRow("Srcstr=\"ABCD\", Ind1=2, Ind2=3, Str=\"-\"", "Out = \"AB-CD\""),
              ComputationRow("Srcstr=\"Cat\", Ind1=0, Ind2=1, Str=\"My \"", "Out = \"My Cat\""),
            ),
          futureUseTitle = "Dynamic Text Patching",
          futureUseRecipe = "Insert tags, dividers, or missing letters at computed Ind1/Ind2 positions inside live Strings.",
        )

      ComponentType.MEMORY_1BIT ->
        ManualEntry(
          type = type,
          explanation = "Permanent 1-bit Universal memory. Sav stores Val; Rel latches the saved value onto Out so it stays emitted even after Rel turns off, only changing when Rel triggers again or Rst restores the configured Default Value (default Undefined). Stored Value can also be edited directly in Config.",
          formula = "Sav -> store Val | Rel -> latch Out | Rst -> Default Value",
          computations =
            listOf(
              ComputationRow("Val=42, Sav=TRUE", "Saves 42 permanently"),
              ComputationRow("Rel=TRUE -> Rel=FALSE", "Out latches to 42 and stays 42"),
              ComputationRow("Sav 99 (Rel=FALSE), then Rel=TRUE", "Out updates to 99"),
              ComputationRow("Rst=TRUE (Default=Undef)", "Restores Saved to -- (Default Value)"),
            ),
          futureUseTitle = "Latched Persistent Register",
          futureUseRecipe = "Edit Stored Value or Default Value in Config, or wire Buttons to Sav, Rel, and Rst to latch Numbers, Bools, or Strings permanently.",
        )

      ComponentType.MEMORY_8BIT ->
        ManualEntry(
          type = type,
          explanation = "Permanent 8-slot Universal memory storing 8 independent values at addresses 1 through 8. Set stores a value at the active Addr and keeps it permanently across address switches unless cleared by Clr (current Addr only) or reset in Config.",
          formula = "Addr (1..8) selects slot | Set writes | Clr clears current slot",
          computations =
            listOf(
              ComputationRow("Addr = 1, Set = \"KEY\"", "Stores \"KEY\" at Slot 1; Out = \"KEY\""),
              ComputationRow("Addr = 2, Set = 99", "Stores 99 at Slot 2; Slot 1 keeps \"KEY\""),
              ComputationRow("Addr = 1, Clr = TRUE", "Clears Slot 1 only; Slot 2 keeps 99"),
            ),
          futureUseTitle = "8-Slot Palette or Data Bank",
          futureUseRecipe = "Drive Addr with a Counter (1..8) to cycle through 8 saved preset colors, messages, or numbers.",
        )

      ComponentType.RGB_SOURCE ->
        ManualEntry(
          type = type,
          explanation = "Color picker source with a circular HSV color wheel inside Config. Picking a color sets its Hex value, translates it live to RGB(R, G, B), and includes Copy/Paste buttons below the wheel.",
          formula = "Wheel Hex -> RGB(R, G, B) output",
          computations =
            listOf(
              ComputationRow("Hex = #FF0000", "Out = RGB(255, 0, 0)"),
              ComputationRow("Hex = #38BDF8", "Out = RGB(56, 189, 248)"),
              ComputationRow("Paste \"#00E676\"", "Updates wheel & outputs RGB(0, 230, 118)"),
            ),
          futureUseTitle = "Visual Color Generator",
          futureUseRecipe = "Wire RGB Source -> HEX Encoder -> Lamp or 8x8 Screen to customize colors interactively.",
        )

      ComponentType.HEX_ENCODER ->
        ManualEntry(
          type = type,
          explanation = "Translates an incoming RGB(R, G, B) signal into an orange #RRGGBB Hex Color output for Screens, 8x8 matrices, and Lamps.",
          formula = "Out = #RRGGBB from RGB(R, G, B)",
          computations =
            listOf(
              ComputationRow("In = RGB(255, 145, 0)", "Out = #FF9100"),
              ComputationRow("In = RGB(0, 230, 118)", "Out = #00E676"),
              ComputationRow("Unwired fallback (56, 189, 248)", "Out = #38BDF8"),
            ),
          futureUseTitle = "RGB-to-Display Bridge",
          futureUseRecipe = "Place HEX Encoder after RGB Source or 8-Bit Memory to tint Screen text, 8x8 pixels, or Lamp glow.",
        )

      ComponentType.COLOR_MIXER ->
        ManualEntry(
          type = type,
          explanation = "Blends two color inputs A and B (Hex Color or RGB) by averaging their channels, outputting both a #RRGGBB Hex tag and an RGB visual signal.",
          formula = "Out = Avg(A, B) -> Hex & RGB",
          computations =
            listOf(
              ComputationRow("#FF0000 + #0000FF", "#800080 | RGB(128, 0, 128)"),
              ComputationRow("RGB(255,255,0) + #0000FF", "#808080 | RGB(128, 128, 128)"),
            ),
          futureUseTitle = "Dynamic Color Blending",
          futureUseRecipe = "Blend two RGB Sources or status colors before driving Lamps, Screens, or 8x8 Displays.",
        )

      ComponentType.HEX_PARSER ->
        ManualEntry(
          type = type,
          explanation = "Splits a Hex Color, RGB, or hex string input into separate R, G, and B channels as 2-char uppercase hex strings or 0–255 numerals when Numeral is checked.",
          formula = "In(#RRGGBB) -> R, G, B",
          computations =
            listOf(
              ComputationRow("#1A80FF (Numeral=OFF)", "R=\"1A\", G=\"80\", B=\"FF\""),
              ComputationRow("#1A80FF (Numeral=ON)", "R=26, G=128, B=255"),
            ),
          futureUseTitle = "Per-Channel Logic Control",
          futureUseRecipe = "Enable Numeral to feed parsed Red, Green, or Blue brightness into Math blocks or Gauges.",
        )

      ComponentType.VECTOR2_COMBINER ->
        ManualEntry(
          type = type,
          explanation = "Combines two separate Number inputs X and Y into a single Vector2 (X, Y) output. When unwired, uses configured X and Y fallback numbers.",
          formula = "Out = Vector2(X, Y)",
          computations =
            listOf(
              ComputationRow("X = 3, Y = 4", "Out = (3, 4)"),
              ComputationRow("X = -2.5, Y = 1.25", "Out = (-2.5, 1.25)"),
              ComputationRow("Unwired (Fallback X=1, Y=2)", "Out = (1, 2)"),
            ),
          futureUseTitle = "Combine Counters Into Vector2",
          futureUseRecipe = "Wire two Counters into Vector2 Combiner X & Y, then route Out into Distance or an 8x8 Screen with Vector2 Input enabled.",
        )

      ComponentType.VECTOR2_SPLIT ->
        ManualEntry(
          type = type,
          explanation = "Takes one Vector2 (X, Y) input and splits it into two separate Number outputs: X and Y. When unwired, outputs configured fallback constants X and Y.",
          formula = "Vec (X, Y) -> Out X = X, Out Y = Y",
          computations =
            listOf(
              ComputationRow("Vec = (3.483, -1.629)", "X = 3.483, Y = -1.629"),
              ComputationRow("Vec = (0, 5.25)", "X = 0, Y = 5.25"),
              ComputationRow("Unwired (Const X=2, Y=-4)", "X = 2, Y = -4"),
            ),
          futureUseTitle = "Tap Coordinate Plotter",
          futureUseRecipe = "Wire Touchscreen Out -> Vector2 Split Vec, then route X & Y to Floor or Screens to plot or inspect your exact tap coordinates.",
        )

      ComponentType.VECTOR2_DIST_DIAGONAL ->
        ManualEntry(
          type = type,
          explanation = "Calculates the direct diagonal Euclidean distance √((Bx-Ax)² + (By-Ay)²) between two Vector2 positions Pos A and Pos B (up to 3 decimals). Tap in Overview to inspect the Pos A -> Pos B interjecting arrow plane.",
          formula = "Dist = hypot(Bx - Ax, By - Ay)",
          computations =
            listOf(
              ComputationRow("Pos A = (0, 0), Pos B = (3, 4)", "Dist = 5"),
              ComputationRow("Pos A = (1, 2), Pos B = (4, 6)", "Dist = 5"),
              ComputationRow("Pos A = (-2, 1), Pos B = (0, 1)", "Dist = 2"),
            ),
          futureUseTitle = "Two-Point Target Rangefinder",
          futureUseRecipe = "Wire Touchscreen (Screen) -> Pos A and a target Constant/Combiner -> Pos B to measure live distance between them.",
        )

      ComponentType.VECTOR2_DIST_STRAIGHT ->
        ManualEntry(
          type = type,
          explanation = "Calculates shortest straight-line horizontal + vertical pathfinding distance |Bx - Ax| + |By - Ay| between Pos A and Pos B. Tap in Overview to see the X/Y interjecting arrow legs.",
          formula = "Dist = |Bx - Ax| + |By - Ay|",
          computations =
            listOf(
              ComputationRow("Pos A = (0, 0), Pos B = (3, 4)", "Dist = 7"),
              ComputationRow("Pos A = (1, 2), Pos B = (4, 6)", "Dist = 7"),
              ComputationRow("Pos A = (-1, 2), Pos B = (1, 2)", "Dist = 2"),
            ),
          futureUseTitle = "Two-Point Grid Step Budget",
          futureUseRecipe = "Compare Touchscreen Pos A against any Position B to measure orthogonal X+Y steps between them.",
        )

      ComponentType.VECTOR2_NORMALIZE ->
        ManualEntry(
          type = type,
          explanation = "Outputs the normalized unit vector length as a Number: 1 whenever the Vector2 has non-zero length, or 0 at (0, 0).",
          formula = "Len = (hypot(X, Y) > 0) ? 1 : 0",
          computations =
            listOf(
              ComputationRow("Vec = (3, 4)", "Len = 1"),
              ComputationRow("Vec = (-0.25, 0.5)", "Len = 1"),
              ComputationRow("Vec = (0, 0)", "Len = 0"),
            ),
          futureUseTitle = "Non-Zero Vector Activity Detector",
          futureUseRecipe = "Wire any Vector2 sensor into Normalize -> Equal (B = 1) to check whether the vector points away from origin.",
        )

      ComponentType.VECTOR2_MAGNITUDE ->
        ManualEntry(
          type = type,
          explanation = "Outputs the Number magnitude (vector length) of the incoming Vector2 coordinate, rounded accurately to max 3 decimal places.",
          formula = "Mag = √(X² + Y²)",
          computations =
            listOf(
              ComputationRow("Vec = (5, 12)", "Mag = 13"),
              ComputationRow("Vec = (2, 3)", "Mag = 3.606"),
              ComputationRow("Vec = (0, 0)", "Mag = 0"),
            ),
          futureUseTitle = "Touch Strength / Excursion Meter",
          futureUseRecipe = "Display Magnitude on a Screen or feed into Round to track distance from origin with 3-decimal precision.",
        )

      ComponentType.TOUCHSCREEN ->
        ManualEntry(
          type = type,
          explanation = "Touchscreen (Screen) captures the exact Cartesian (X, Y) coordinates whenever you tap anywhere on the canvas in Interact mode, outputting a 3-decimal Vector2.",
          formula = "Tap Screen (wx, wy) -> Out = Vector2(X, Y)",
          computations =
            listOf(
              ComputationRow("Tap near (2.438, -1.813)", "Out = (2.438, -1.813)"),
              ComputationRow("Tap origin (0, 0)", "Out = (0, 0)"),
              ComputationRow("Wire Out -> Screen", "Displays (X, Y) up to 3 decimals"),
            ),
          futureUseTitle = "Interactive Canvas Radar",
          futureUseRecipe = "Connect Touchscreen (Screen) Out -> Distance (Diagonal) or Vector2 Split to react to taps anywhere on the grid.",
        )

      ComponentType.TOUCHSCREEN_COMPONENT ->
        ManualEntry(
          type = type,
          explanation = "Touchscreen (Component) acts as a dedicated touch pad: it ONLY updates its Vector2 (X, Y) coordinates when you tap directly inside this component in Interact mode.",
          formula = "Tap Inside Component -> Out = Vector2(X, Y)",
          computations =
            listOf(
              ComputationRow("Tap inside component tile", "Out updates to (wx, wy)"),
              ComputationRow("Tap elsewhere on canvas", "Out stays latched on last pad tap"),
              ComputationRow("Multiple Touchscreens", "Screen updates everywhere; Component pad stays isolated"),
            ),
          futureUseTitle = "Isolated Control Pad Zone",
          futureUseRecipe = "Use Touchscreen (Component) alongside regular Buttons so tapping buttons or blank grid never overwrites this sensor's coordinates.",
        )

      ComponentType.UI_PLACER ->
        ManualEntry(
          type = type,
          explanation = "UI Placer creates a live interactive HUD control overlay inside Grounds. Configure Toggleable, Size, and press Placement to position & resize the button on the Grounds HUD grid, then connect its Bool Rel output to drive vehicle wheels.",
          formula = "Grounds HUD Button Press/Toggle -> Bool (Rel)",
          computations =
            listOf(
              ComputationRow("Momentary (Toggleable = OFF)", "Rel = TRUE while held on Grounds; FALSE on release"),
              ComputationRow("Toggleable = ON", "Tap alternates Rel between TRUE and FALSE"),
              ComputationRow("Wire Rel -> Mux -> Wheel", "Switches forward (+Speed) or reverse (-Speed) live while driving"),
            ),
          futureUseTitle = "On-Screen Vehicle Throttle & Reverse Controls",
          futureUseRecipe = "Place two UI Placers (Left & Right), route them through Mux components with +25 / -25 Constants, and bind via Connections to your 2x2 Wheels.",
        )

      ComponentType.SOURCE_INPUT ->
        ManualEntry(
          type = type,
          explanation = "Universal Vehicle-to-Logics receiver. Its Veh input accepts ONLY a Vehicle Connection (shows no wires on the canvas and appears grayed out) and emits the live vehicle telemetry signal cleanly out of its Out node.",
          formula = "Vehicle Connection (Grayed Veh In) -> Out (Universal)",
          computations =
            listOf(
              ComputationRow("Bind Vehicle Forward Velocity (VX)", "Out emits live horizontal velocity Number"),
              ComputationRow("Bind Vehicle Position (X, Y)", "Out emits Vector2(X, Y) coordinates"),
              ComputationRow("Try regular wire to Veh node", "Rejected — Veh node is grayed out & Connection-only"),
            ),
          futureUseTitle = "Live Speedometer & Auto-Brake",
          futureUseRecipe = "Bind Vehicle Velocity (VX) into Source Input -> Round -> Screen to display live speed, or compare against a threshold to auto-brake.",
        )

      ComponentType.SOURCE_OUTPUT ->
        ManualEntry(
          type = type,
          explanation = "Universal Logics-to-Vehicle bridge. Accepts any Universal Circuitry wire on its left In node and exposes it on a grayed-out Veh output node (shows no regular wires on canvas) exclusively for Vehicle Connections.",
          formula = "In (Universal Wire) -> Vehicle Connection (Grayed Veh Out)",
          computations =
            listOf(
              ComputationRow("In = +25 (from Mux / Math)", "Available in Connections to drive Wheel Speed"),
              ComputationRow("In = Bool TRUE / FALSE", "Drives Wheel active (+1 / 0) via Connections"),
              ComputationRow("Try regular wire from Veh node", "Rejected — Veh node is grayed out & Connection-only"),
            ),
          futureUseTitle = "Clean Vehicle Bus Output",
          futureUseRecipe = "Route computed throttle math through Source Output so Vehicle Wheels link cleanly to one labeled hub in Connections.",
        )
    }
}
