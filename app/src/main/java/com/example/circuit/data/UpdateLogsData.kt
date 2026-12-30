package com.example.circuit.data

data class UpdateLogVersion(
  val version: String,
  val title: String,
  val isPresent: Boolean = false,
  val highlights: List<String>,
)

object UpdateLogsRepository {
  val versions: List<UpdateLogVersion> =
    listOf(
      UpdateLogVersion(
        version = "3.07",
        title = "Hidden Pressure, Gunpowder, Pairing Fixes & Propulsion Buffs",
        isPresent = true,
        highlights =
          listOf(
            "Circuitry pairing fixes: Tachometer RPM now links properly in Connections, Flow Restrictor (Flow %), RPM Governor (Target RPM), TNT (Detonate), and Gunpowder (Ignite) all expose wire inputs, and Source Input nodes now enforce locked signal-type checks.",
            "Hidden liquidic pressure system: gas (Air Bag/Tank bursts, active Gas Output vents, TNT, and Gunpowder) creates 1.5x thicker invisible pressure that pushes unanchored bodies with outward force and pops the weakest welded joint into a separate vehicle group when crammed.",
            "Propeller & Ionex buffs: Propeller is now 3x stronger with a remodeled thicker base cap, pillar, and center hub cap paired with thin blades; Ionex is now 2.5x stronger.",
            "Smoke & steam physics: removed underwater Ionex steam in Ocean, and Ionex thrust smoke now collides, bounces, and deflects off the ground.",
            "New Armaments (Force) part — Gunpowder: deals 0.5x TNT damage, generates far more pressure than TNT when ignited by wire, pressure, or impact, and features a Compressed (1–5) multiplier config.",
          ),
      ),
      UpdateLogVersion(
        version = "3.06",
        title = "Side Welding, Constant Gas Output, RPM Sync & Tank Tracks",
        isPresent = false,
        highlights =
          listOf(
            "Welding fix: functional and structural parts touching the sides or bottom of a top-actuated joint host (Servo, Separator, Pneumatic Piston, Revolute, Prismatic) now weld to the vehicle body during run while keeping the must-be-welded top face isolated.",
            "Gas Output fix: removed its control keybind, toggle, and wire gate so Gas Output constantly vents whatever gas pressure is piped into it.",
            "Rotation sync fix: Wheel, Tracks, Ionex, and Propeller speed now directly scales 1:1 with live rotational RPM (speeding up as rotation climbs and slowing smoothly as a Flywheel drains).",
            "Tracks model upgrade: crisp small sprocket/idler wheels at both ends, and resizing longer dynamically adds extra road wheels and tread cleats (plus matching ground-contact rollers).",
            "Stacking resize weight: each resize unit adds weight additively (e.g. W, W+W, W+W+W, ...).",
          ),
      ),
      UpdateLogVersion(
        version = "3.05",
        title = "Rotation Sync, Pressure Valves, Physics Stability & Color Tools",
        isPresent = false,
        highlights =
          listOf(
            "Rotation synchronization: RPM transfers directly across pulleys; Flywheel stores and drains speed slowly in lockstep with consuming parts.",
            "New Rotation & Sensor parts: RPM Governor (caps high speed while keeping low speed unchanged) and Tachometer (numeral RPM sensor for any rotating part).",
            "Pressure dynamics: high pressure speeds up actuators, gas releases instantaneously when used, and Air Bags / Air Tanks now feature clear sight-glass fill gauges.",
            "New Pressure parts: Gas Output (vents pressure for propulsion thrust), Relief Valve (auto-opens above PSU limit), Shutoff Valve (on/off GAS keybind), and Flow Restrictor (Increase/Decrease Flow keybinds).",
            "Pressure Meter config now exclusively selects gas-storage blocks (Air Tanks & Air Bags); added Left/Right keybinds for Servo.",
            "Physics stability fixes: flat-landing manifold stabilization stops falling blocks from spinning suddenly on ground impact, and resting angle sleep prevents degree jitter on flat ground.",
            "New Circuitry Color tools: Color Mixer (blends two Hex/RGB inputs into Hex tag + RGB visual outputs) and Hex Parser (splits Hex into separate R/G/B strings or 0–255 numerals).",
          ),
      ),
      UpdateLogVersion(
        version = "3.0",
        title = "Models, Strict Welding, Physics Fix & Full Showcase",
        isPresent = false,
        highlights =
          listOf(
            "Model improvements: Spring Launcher redesigned as a gray block with a crisp white top panel; Caster now features a centered gray swivel circle.",
            "Rotation fixes: Spring Launcher and Pneumatic Piston now rotate properly at all angles; Separator center chevron arrow now rotates to match its hazard split-seam face.",
            "Strict Welding Tool rules: Servo, Separator, and Pneumatic Piston top faces require explicit welds; non-welded touching parts are excluded for seamless movement, and manual welds enforce touching & applicable parts.",
            "Pneumatic Piston extends freely without Air in Easy and Normal modes and translates its welded top assembly.",
            "Physics stability fix: symmetric contact impulse sweeps, precomputed restitution, and tighter resting sleep eliminate random sudden CCW rotation and leftward drift.",
            "Completed Advertisement Slides 3–7: Ocean Depth, Four Realms (blended circles), Stats & Version Journey (1.0 → 3.0), 2D Sideswipe Fingertip, and Development & Production finale.",
          ),
      ),
      UpdateLogVersion(
        version = "2.95",
        title = "Advertisement",
        isPresent = false,
        highlights =
          listOf(
            "Added Advertisement in Settings: fullscreen minimalistic 7-slide showcase with a tiny top-right close button and animated vector logos.",
            "Slide 1 (Orange): \"Meet Circuitry\" with an animated sketched Component Chip logo, \"Now with Ingrounds\" with an animated black sketched World globe, and \"Build beyond boundaries\" in custom display & mono typography.",
            "Slide 2 (Black): \"Space exploration exists with a reason to extend everything to what you want.\" with an animated sketched rocket launching off with an exhaust trail and stopping mid-flight.",
            "Slides 3–7 are reserved in the 7-slide indicator strip for upcoming reveals.",
          ),
      ),
      UpdateLogVersion(
        version = "2.9",
        title = "Pressure, Depth, Durability & Armament",
        isPresent = false,
        highlights =
          listOf(
            "Model & category updates: Flywheel now has a solid square block backing; Rotation moved under Movement as a subcategory visible only in Pre-Hardmode / Hardmode; Armament category unlocked.",
            "Fixes & removals: Fixed Heavy Tracks ground roller contact so Tracks drive smoothly; removed Brakes completely.",
            "New Pipe connection tool in Build: connect Air/Gas/Pressure parts (Air Pump, Air Bag, Air Tank, Valve, Pneumatic Piston, Pressure Meter) while automatically rejecting incompatible parts.",
            "Full X & Y follow camera in Grounds tracks vehicles everywhere including deep ocean trenches and high altitudes.",
            "Dynamic Pressure, Depth & Durability: deep sea gets pitch dark with crushing hydrostatic pressure; every part has configurable Durability and breaks/pops on excessive impacts, blasts, or pressure.",
            "New configs: Toggle checkboxes on Clutch, Electrical Motor, Pneumatic Piston, and Valve; Controllable checkbox on every keybinded part (hides keybinds when disabled).",
            "New parts: Pneumatic Piston, Air Pump (Pre-Hardmode/Hardmode), Air Bag (50 air/scale, pops), Air Tank (500 air/scale, pops), Valve (auto in/out), Spring Loaded (1->2 block fling), TNT (Force/Range/Power, explodes on force/pressure), and Pressure Meter sensor.",
            "Enclosed vehicle detection: airtight cavities display subtle interior marks in Grounds and accumulate pressure based on volume and wall durability.",
          ),
      ),
      UpdateLogVersion(
        version = "2.85",
        title = "Realistic Models & Prismatic Fix",
        isPresent = false,
        highlights =
          listOf(
            "Tracks model overhaul: continuous crawler belt with animated cleats, inner road wheels, and smaller sprocket/idler wheels at each end.",
            "Propeller model overhaul: open mechanical mount (not a square block) with a base cap, central pillar, spinning blades that extend and retract dynamically with rotation, and a top center spinner cap.",
            "All-steel Flywheel overhaul: thick machined steel inertia wheel (no black rubber) that spins when fed rotational input and fades gradually (small by small) while spinning until consumed.",
            "Prismatic Joint bug fix: linear slider track bounds and inertial slide physics now strictly match the joint's own size.",
          ),
      ),
      UpdateLogVersion(
        version = "2.8",
        title = "Mechanical, Rotation & Hardmode",
        isPresent = false,
        highlights =
          listOf(
            "Added Rotation category & Pulley Connect tool in Build: wire Output / Relay / Input rotational drive belts between Electrical Motor, Combustion Engine, Clutch, Flywheel, and Movement parts.",
            "Added Pre-Hardmode and Hardmode in Settings: Movement parts (except Revolute, Prismatic, Caster) require rotational power from connected engines/motors (with or without Keybinds).",
            "Added new Structure & Movement parts: Revolute Joint, Prismatic Joint, Caster, Heavy Tracks, Concave Brakes (with thermal melting physics), and directional Propeller.",
            "Servo & Seperator side-welding overhaul, customizable Separator/Wheel/Track/Brake/Propeller/Motor/Clutch keybinds, and 3x Ionex thrust power.",
            "Aerodynamic drag with high-speed 750+ sps dense-wind barrier, Cyan atmosphere, automatic Layer 2 structural backing, per-run state reset, and removed Wheel movement glow bug.",
          ),
      ),
      UpdateLogVersion(
        version = "2.7",
        title = "Performance Update",
        isPresent = false,
        highlights =
          listOf(
            "Major Ingrounds FPS & low-end device optimizations: adaptive frame pacing, lighter physics solver allocations, primitive terrain buffers, off-screen particle culling, and a calm Sea flat-line fast path.",
            "Added Easy Mode checkbox in Settings: removes the UI category in Logics and unlocks direct control of functional parts without wiring.",
            "Added Keybinds button beside Grounds | Build | Logics in Easy Mode with drag-to-move, single-edge resize arrows, low-hue placement boxes, and a hovering name + tag(s) pill when selected.",
            "Smart Keybind grouping: same key + same content type combine into one shared holdable key; same key + different content types stay separate.",
            "Preloaded Ionex config: Thrust (auto 100 default), Power (100% constant slider), and customizable Keybind (instant holdable 100%).",
            "Preloaded Wheel config: A (reverse) & D (forward) preloaded keys with Max Speed and Torque sliders.",
          ),
      ),
      UpdateLogVersion(
        version = "2.6",
        title = "Propulsion, Physics Parts, Ripples & Layer Hue",
        isPresent = false,
        highlights =
          listOf(
            "Dynamic Servo actuation: Servos now smoothly slew with angular velocity and spring-damper dynamics toward target angles.",
            "Calm ripple-reactive Ocean: Sea water no longer makes constant idle waves and reacts dynamically to splashes, wakes, and thrusters.",
            "Grounds layer separation: your vehicle stays in the layer it spawned on; switching Layer 1 / Layer 2 shows the other layer with your vehicle hued out.",
            "Added Ionex (Movement -> Propulsion): Thrust (unscaled force) & Power (%) inputs with a glowing blue Ion trail.",
            "Added Seperator (Control): BOOL trigger with configurable Force separation slider to detach welded assemblies with impulse.",
            "Added Suspension (Control -> Physics): no-input spring-damper strut with Stiffness and Damping sliders and live compressing coil.",
            "Ocean VFX interaction: Ionex engines firing underwater or partially submerged emit rising steam, evenly spaced bubbles along the trail, and ripples.",
            "Connection control mini icon beside Rotate, compact Grid & Rotation dropdown (1 / 90° default), Build Layer 2 Structure-only decor, and low-hue Logics UI placement.",
          ),
      ),
      UpdateLogVersion(
        version = "2.5",
        title = "Improvements and Stuff",
        isPresent = false,
        highlights =
          listOf(
            "Collision improvement: welded and Weld-tool bodies now collide with each other using exact shape physics (circle-circle, circle-polygon, and SAT polygon-polygon) and Servo-rotated parts collide accurately with the ground.",
            "Servo improvements: parts attached/welded on a Servo's sides and bottom are now taken as solidly Welded to the main vehicle body instead of splitting off.",
            "Added Radar (Sensors): hidden vision cone (configurable degrees) detecting the nearest block/vehicle inside its vision and outputting its Vector2 (X, Y) position.",
            "Added Heat Seeker Radar (Sensors): hidden vision cone targeting only the nearest heated block/vehicle inside its vision.",
            "Added Heat physics: heated Wheels warm up dynamically from motor effort and ground friction/slip, cool toward ambient over time, glow thermally in Grounds, and trigger Heat Seeker Radar.",
          ),
      ),
      UpdateLogVersion(
        version = "2.4",
        title = "Sensors, Servo, Two-Type Welding, Revamped Connections & Screen UI",
        isPresent = false,
        highlights =
          listOf(
            "Overhauled additional physics with live Momentum, Speed, net Force (X/Y), and dashed Trajectory arc prediction in Grounds.",
            "Revamped Connections: removed the top-left Connections button; tapping any functional part opens Content | #Tag with In/out | Src rows filtering only compatible Src components.",
            "Switched tagging for all functional Contents and Source Input/Output components to sequential counting from 001 to 999.",
            "Unlocked Sensors and Control categories in Build with Angle Sensor (Block & Vehicle Angle), Weight Sensor (live N weight), and Servo (rotation-aware top-side actuation).",
            "Implemented Two-Type Welding: automatic run weld (ignores Weld tool groups) and explicit Weld tool groups with drag-and-connect dots plus tap-to-pair; added Servo top-side drawback split rule.",
            "Added chunk-cached in-view terrain rendering, removed the 4 rotation arrows from Build Config, and removed the Baseplate / Infinite Grounds label from Grounds.",
            "Replaced all Switches globally with Checkboxes, renamed UI Placer mode to Holdable checkbox, and added UI -> Screen UI live HUD readout.",
          ),
      ),
      UpdateLogVersion(
        version = "2.3",
        title = "Free-Will Physics, Weld Tool, 4-Way Rotate & Smooth Grounds",
        isPresent = false,
        highlights =
          listOf(
            "Overhauled Ingrounds physics with exact per-part hitboxes (blocks, wedges, tires, and caps), true impulse bounces, reaction pitch torque, multi-body drops, and free 360° tumbling with zero scripted angle clamps.",
            "Remodeled Wedged Wheel into an upside-down wedge half cap and added Flip Wedge checkbox (visible only when Wedged is enabled).",
            "Removed size/scale sliders from the Ingrounds Configuration panel — scaling stays directly on the red and blue canvas handles.",
            "Added free 4-way rotation controls (Up / Right / Down / Left) in Ingrounds Build with matching visuals and hitboxes.",
            "Added standalone Weld tool in Ingrounds Build (tap two parts to link/unlink weld visuals; saved with workspace for upcoming features).",
            "Split backend physics and save storage into focused modular packages for cleaner maintenance and faster access.",
            "Fixed Ingrounds gameplay lag by reusing draw paths, caching brushes, lightening terrain rendering, and caching physics clusters.",
          ),
      ),
      UpdateLogVersion(
        version = "2.2",
        title = "Tag Connections, Live Physics, Clamp & Auto-Save",
        isPresent = false,
        highlights =
          listOf(
            "Added automatic save & restore for both Circuitry (Components) and Ingrounds (Contents) when closing or minimizing.",
            "Redesigned Ingrounds Config panel into a compact Slider-only panel with no Val Changer; Wheel config now has Wedged checkbox.",
            "Added sleek solid Wheel models with opaque half-block or sloped Wedge caps and no spoke/tread lines.",
            "Overhauled Ingrounds physics with live mass, weight, center of mass, balance/tipping, inertia, rotation, friction, net force, and wheel torque.",
            "New 2-column Tag-based Connections UI (001–999 tags) routed strictly through Source Input/Output with dynamic node typing.",
            "Wheel connections now support both Torque (Number) and Speed (Number, negative reverse / positive forward).",
            "Added Gates -> Numeral Clamp component (Val, Min, Max -> Out).",
            "Cleaned up Component Configure header and simplified Settings overlay.",
          ),
      ),
      UpdateLogVersion(
        version = "2.1",
        title = "Landscape Workbench, Settings & Vehicle Bridge",
        isPresent = false,
        highlights =
          listOf(
            "Updated Logics Landscape UI: Left vertical tool rail (briefly expands name on tap) and bottom Component Panel.",
            "Merged Debugger and Update Logs into a 2-in-1 Settings hub paired with Manual Book and Saves in the bottom-right corner.",
            "Added configurable Category UI in Settings: Vertical Bar (right-middle expanding logos, default) or Component Bar (Up/Down arrows inside Component Panel).",
            "Fixed Ingrounds Build part move, opposite-side scaling handles, tray drag-and-drop, and single-edge HUD resize arrows.",
            "Removed Drag/Scaleable text subtitles from Build items for a cleaner Ingrounds tray.",
            "Added Universal Source Input & Source Output components with grayed-out Vehicle Connection-only nodes and Guide Book documentation.",
          ),
      ),
      UpdateLogVersion(
        version = "2.0",
        title = "Ingrounds Build: Live Vehicles & Infinite Terrain",
        isPresent = false,
        highlights =
          listOf(
            "Locked app to Landscape Fullscreen with Top-Left navigation across Grounds, Build, Logics, and Connections.",
            "Added Grounds: 2D open world featuring a 50-width spawn Baseplate into infinite volumetric Grass and Dirt terrain.",
            "Added Vehicle Build mode with drag-and-drop 1x1 Block, 1x1 Wedge, and 1x1..5x5 uniform-scaling 2x2 Wheel + fender.",
            "Added red/blue opposite-side scale dots, corner Configuration with Rotate, and Val Changer defaulting to step 10 on wheels.",
            "Added Connections to wire Logics Number outputs directly into vehicle wheels (positive forward, negative reverse).",
            "Added UI -> UI Placer component with Toggleable, Size, and live Grounds HUD Placement mode with red/blue resize arrows.",
          ),
      ),
      UpdateLogVersion(
        version = "1.9+",
        title = "Update Logs, Val Changer & Clean Panels",
        isPresent = false,
        highlights =
          listOf(
            "Added per-launch Update Logs viewer covering Present and past versions.",
            "Revamped Overview into stacked single-input and single-output stats with color squares and literal Hex values.",
            "Standardized numeric precision to 3 decimals max (e.g. 1.000) across math, vectors, and Round (0..3).",
            "Added connected Val Changer step bar above every numeric Value Changer (x10, /10, custom steps up to 3 decimals).",
            "Build palette now keeps a constant height with separate floating Subcategory tabs above Sections.",
            "Removed component coordinates from info panels and removed Canvas label from Saves while saving version tags.",
            "Wired inputs in Configure now display WIRED cleanly, and Mux 4:1 / Mux 6:1 info bars stay compact.",
            "Expanded Debugger with 10 randomized in/out wiring mixes and 5 standalone Config Proper/Improper checks per part.",
          ),
      ),
      UpdateLogVersion(
        version = "1.9",
        title = "Vector2 Combiner, Dual Inputs & Hex/RGB Displays",
        highlights =
          listOf(
            "Added Vector2 Combiner (X + Y -> Vector2) and second Pos B input on Distance components.",
            "Screen, 8x8 Matrix, and Lamp accept both RGB and Hex color nodes on a single color input.",
            "Added Vector2 Input toggle and pixel picker integration on Display configuration.",
          ),
      ),
      UpdateLogVersion(
        version = "1.8",
        title = "Color Logic, 8-Bit Memory & Cross-Component Scan",
        highlights =
          listOf(
            "Added RGB Source circular HSV picker, HEX Encoder, Lamp, and permanent 8-Bit Memory (slots 1..8).",
            "Added String, Vector2, RGB, and Hex modes to Universal Constant.",
            "Upgraded Debugger with Proper and Improper cross-component wiring matrix scans.",
          ),
      ),
      UpdateLogVersion(
        version = "1.75",
        title = "Background Debugger & 10-Combo Verification",
        highlights =
          listOf(
            "Added background playtest execution with live progress notifications.",
            "Expanded per-component verification to 10 mixed Proper and Improper connection combinations.",
          ),
      ),
      UpdateLogVersion(
        version = "1.7",
        title = "Overview Inspector, Cartesian Plane & Vector2 Tools",
        highlights =
          listOf(
            "Introduced Overview tool with first-visit tips, live Display pixel map, and Distance Cartesian plane.",
            "Added Distance (Diagonal/Straight), Normalize, Magnitude, Touchscreen (Component), Mux 4:1, and Mux 6:1.",
          ),
      ),
      UpdateLogVersion(
        version = "1.5",
        title = "Vector2 Coordinates, Sensors & String Suite",
        highlights =
          listOf(
            "Added Vector2 Split, Touchscreen sensor, String Lowercase, Uppercase, and Insert.",
            "Expanded Manual Book with node abbreviations and step-by-step examples.",
          ),
      ),
      UpdateLogVersion(
        version = "1.4",
        title = "Live Engine Debugger & Mux 2:1",
        highlights =
          listOf(
            "Added live backend inspection and Props/Wiring tools inside the Debugger overlay.",
            "Added Universal 2-input Multiplexer (Mux) and configurable constant inputs per component.",
          ),
      ),
      UpdateLogVersion(
        version = "1.3",
        title = "Memory Latch, Multi-Resolution Matrix & Bot",
        highlights =
          listOf(
            "Added 1-Bit Memory stored/default value configuration and sticky release latching.",
            "Added 8x8, 16x16, 32x32, and 64x64 Display resolution options plus the automated Bug Tester Bot.",
          ),
      ),
      UpdateLogVersion(
        version = "1.0",
        title = "Core Canvas, Gates, Math & Saves",
        highlights =
          listOf(
            "Initial Circuitry grid workbench with Logic Gates, Math operations, Controls, Screens, Manual Book, and 3-Slot JSON Saves.",
          ),
      ),
    )
}
