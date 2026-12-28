package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Pure AMOLED canvas & surfaces
val AmoledBlack = Color(0xFF000000)
val GridMinor = Color(0xFF141820)
val GridMajor = Color(0xFF1F2633)
val SurfacePanel = Color(0xFF0D1016)
val SurfaceCard = Color(0xFF151A24)
val SurfaceElevated = Color(0xFF1E2533)
val BorderSubtle = Color(0xFF2B3445)
val BorderActive = Color(0xFF4C5B75)

// Text hierarchy
val TextPrimary = Color(0xFFF3F6FA)
val TextSecondary = Color(0xFF9BA5B8)
val TextMuted = Color(0xFF636D80)

// Circuit Node & Signal colors (exact spec)
val NodeBoolOrange = Color(0xFFFF9100)
val NodeBoolOrangeDim = Color(0xFF663B00)
val NodeNumberGreen = Color(0xFF00E676)
val NodeNumberGreenDim = Color(0xFF004D28)
val NodeUniversalWhite = Color(0xFFFFFFFF)
val NodeUniversalDim = Color(0xFF5A6270)
val NodeStringAmber = Color(0xFFFFC107)
val NodeStringAmberDim = Color(0xFF5C4300)
val NodeVectorPurple = Color(0xFFA855F7)
val NodeVectorPurpleDim = Color(0xFF4A1D7A)
val NodeRgbCyan = Color(0xFF22D3EE)
val NodeRgbCyanDim = Color(0xFF0E4D5A)
val NodeHexOrange = Color(0xFFFF5500)
val NodeHexOrangeDim = Color(0xFF5E2000)

val RainbowColors =
  listOf(
    Color(0xFFFF3B30),
    Color(0xFFFF9500),
    Color(0xFFFFCC00),
    Color(0xFF34C759),
    Color(0xFF22D3EE),
    Color(0xFF3B82F6),
    Color(0xFFA855F7),
  )

val RainbowDimColors = RainbowColors.map { it.copy(alpha = 0.38f) }

// Tool & action accents
val AccentCyan = Color(0xFF38BDF8)
val AccentMemoryTeal = Color(0xFF2DD4BF)
val ActionConfirmGreen = Color(0xFF00E676)
val ActionCancelGray = Color(0xFF6B7280)
val ActionRotateBlue = Color(0xFF60A5FA)
val ErrorRed = Color(0xFFFF5252)

// V2.0 Ingrounds Build: Terrain, Vehicle Parts & Handle Colors
val ModeAccentGrounds = Color(0xFF34D399)
val ModeAccentBuild = Color(0xFFF59E0B)
val GroundsSkyTop = Color(0xFF0A3D4D)
val GroundsSkyHorizon = Color(0xFF22D3EE)
val GroundsGrassBright = Color(0xFF3ECF5B)
val GroundsGrassDeep = Color(0xFF228C3C)
val GroundsDirtLight = Color(0xFF6B482B)
val GroundsDirtDeep = Color(0xFF3D2717)
val GroundsDirtPebble = Color(0xFF4F3420)
val GroundsBaseplate = Color(0xFF2A3242)
val GroundsBaseplateTrim = Color(0xFF4B5870)
val VehicleBlockFill = Color(0xFF334155)
val VehicleBlockStroke = Color(0xFF94A3B8)
val VehicleWedgeFill = Color(0xFF3B4A62)
val VehicleWheelTire = Color(0xFF1B1F27)
val VehicleWheelTread = Color(0xFF2F3643)
val VehicleWheelRim = Color(0xFFD0D8E4)
val VehicleWheelFender = Color(0xFF475569)
val ScaleHandleRed = Color(0xFFFF4D4F)
val ScaleHandleBlue = Color(0xFF3B82F6)

// V2.6 Sea (Layer 2) & Low-Hue UI Placement Tokens
val ModeAccentSea = Color(0xFF0EA5E9)
val SeaSurfaceBright = Color(0xFF7DD3FC)
val SeaWaterTop = Color(0xFF0284C7)
val SeaWaterDeep = Color(0xFF082F49)
val SeaFloorLight = Color(0xFF334155)
val SeaFloorDeep = Color(0xFF0F172A)
val LowHueUiSurface = Color(0xFF3A3F47)
val LowHueUiBorder = Color(0xFF6B7280)
val LowHueUiText = Color(0xFF9CA3AF)

// V2.6 Propulsion, Separator, Suspension & Sea VFX Tokens
val IonTrailBlue = Color(0xFF38BDF8)
val IonTrailCore = Color(0xFFE0F2FE)
val SteamVaporWhite = Color(0xFFE2E8F0)
val BubbleOutlineCyan = Color(0xFFBAE6FD)
val SeparatorAccentAmber = Color(0xFFF97316)
val SuspensionCoilMint = Color(0xFF2DD4BF)
val LayerMismatchHue = Color(0xFF7C8A9E)

// V2.8 Joints, Movement, Rotation & Pulley Connect Tokens
val AutoLayer2BackingFill = Color(0xFF1C2534)
val AutoLayer2BackingStroke = Color(0xFF334155)
val JointPivotTeal = Color(0xFF14B8A6)
val PrismaticTrackCyan = Color(0xFF06B6D4)
val CasterForkSteel = Color(0xFF94A3B8)
val TrackSteelDark = Color(0xFF1E293B)
val TrackLinkHighlight = Color(0xFF64748B)
val BrakeCaliperRed = Color(0xFFEF4444)
val BrakePadCopper = Color(0xFFF59E0B)
val PropellerBladeSilver = Color(0xFFE2E8F0)
val MotorElectricBlue = Color(0xFF3B82F6)
val CombustionRustOrange = Color(0xFFEA580C)
val ClutchViolet = Color(0xFFA855F7)
val FlywheelBrassGold = Color(0xFFEAB308)
val PulleyRopeAmber = Color(0xFFFBBF24)
val PulleyRopeShadow = Color(0xFF78350F)
val ModeAccentRotation = Color(0xFFFBBF24)
val ModeAccentPreHardmode = Color(0xFFF59E0B)
val ModeAccentHardmode = Color(0xFFEF4444)

// V2.9 Pressure, Pipe, Depth, Durability, Enclosed Space, Spring Loaded & Armament Tokens
val ModeAccentArmament = Color(0xFFEF4444)
val ModeAccentPressure = Color(0xFF22D3EE)
val PipeTeal = Color(0xFF14B8A6)
val PipeCopper = Color(0xFFFB923C)
val PipeHighlight = Color(0xFF5EEAD4)
val PneumaticPistonSlate = Color(0xFF475569)
val PneumaticPistonRod = Color(0xFFBAE6FD)
val AirPumpBlue = Color(0xFF0EA5E9)
val AirBagPlasticFill = Color(0xFFE0F2FE)
val AirBagPlasticStroke = Color(0xFF7DD3FC)
val AirTankMetalFill = Color(0xFF0F766E)
val AirTankMetalStroke = Color(0xFF5EEAD4)
val ValveAmber = Color(0xFFF59E0B)
val ValveClosedRed = Color(0xFFEF4444)
val ValveOpenGreen = Color(0xFF22C55E)
val SpringLoadedGold = Color(0xFFEAB308)
val SpringLoadedLime = Color(0xFF84CC16)
val TntCrimson = Color(0xFFDC2626)
val TntBandWhite = Color(0xFFF8FAFC)
val PressureMeterEmerald = Color(0xFF10B981)
val SeaAbyssBlack = Color(0xFF020617)
val EnclosedInteriorTint = Color(0xFF38BDF8)
val DurabilityStressAmber = Color(0xFFF59E0B)
val DurabilityCriticalRed = Color(0xFFEF4444)
val FlywheelBackingSlate = Color(0xFF263244)

// V2.95 Advertisement Showcase Tokens
val AdOrangeBg = Color(0xFFFF7A00)
val AdOrangeDeep = Color(0xFFE65C00)
val AdOrangeHighlight = Color(0xFFFFA040)
val AdInkBlack = Color(0xFF0A0A0B)
val AdInkSoft = Color(0xFF23180E)
val AdSpaceBlack = Color(0xFF030305)
val AdSpaceStar = Color(0xFFE5E7EB)
val AdSpaceMuted = Color(0xFF8A8F98)
val AdTrailGlow = Color(0xFFFF9E44)
val AdTrailCore = Color(0xFFFFF7ED)
val AdOceanBlue = Color(0xFF0A4D7C)
val AdOceanDeep = Color(0xFF04223B)
val AdOceanHighlight = Color(0xFF1474AE)
val AdDarkGreenBg = Color(0xFF0B3522)
val AdDarkGreenDeep = Color(0xFF061E13)
val AdDarkGreenCircle = Color(0xFF15803D)
val AdRealmBlue = Color(0xFF2563EB)
val AdRealmBlack = Color(0xFF0C0F14)
val AdRealmCyan = Color(0xFF06B6D4)
val AdWhiteText = Color(0xFFF9FAFB)
val AdProductionBg = Color(0xFF0E1014)
val AdProductionBorder = Color(0xFF2A313C)
val AdProductionDot = Color(0xFF22C55E)
