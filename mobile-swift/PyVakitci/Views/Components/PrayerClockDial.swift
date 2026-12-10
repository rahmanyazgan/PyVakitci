import SwiftUI

public struct PrayerClockDial: View {
    @ObservedObject private var loc = LocalizationManager.shared
    public let prayerTimes: PrayerTimes
    public let activeInfo: ActivePrayerInfo
    public let colors: AppThemeColors
    public let dialSize: CGFloat

    public init(prayerTimes: PrayerTimes, activeInfo: ActivePrayerInfo, colors: AppThemeColors, dialSize: CGFloat = 266) {
        self.prayerTimes = prayerTimes
        self.activeInfo = activeInfo
        self.colors = colors
        self.dialSize = dialSize
    }

    public var body: some View {
        let isLight = !colors.isDark
        let dialScale = min(1.85, max(0.85, dialSize / 276.0))

        ZStack {
            Canvas { context, size in
                let center = CGPoint(x: size.width / 2.0, y: size.height / 2.0)
                let radius = (min(size.width, size.height) / 2.0) - (30.0 * dialScale)
                let baseStroke: CGFloat = 17.0 * dialScale
                let activeStroke: CGFloat = 19.5 * dialScale

                // 1. Background track
                let trackColor = isLight
                    ? Color(hex: 0xE2E8F0)
                    : Color(hex: 0x27272A, alpha: 0.63)
                let trackPath = Path { p in
                    p.addArc(center: center, radius: radius, startAngle: .degrees(0), endAngle: .degrees(360), clockwise: false)
                }
                context.stroke(trackPath, with: .color(trackColor), lineWidth: baseStroke)

                func timeToAngle(_ tStr: String) -> Double {
                    let mins = Double(TimeUtil.timeToMinutes(tStr))
                    return (mins / 1440.0) * 360.0 - 90.0
                }

                let aImsak = timeToAngle(prayerTimes.imsak)
                let aGunes = timeToAngle(prayerTimes.gunes)
                let aOgle = timeToAngle(prayerTimes.ogle)
                let aIkindi = timeToAngle(prayerTimes.ikindi)
                let aAksam = timeToAngle(prayerTimes.aksam)
                let aYatsi = timeToAngle(prayerTimes.yatsi)

                let arcs: [(kind: PrayerKind, start: Double, end: Double, color: Color, pinColor: Color)] = [
                    (.imsak, aImsak, aGunes, AppThemeColors.arcImsak, Color(hex: 0xEA580C)),
                    (.gunes, aGunes, aOgle, AppThemeColors.arcGunes, AppThemeColors.arcGunes),
                    (.ogle, aOgle, aIkindi, AppThemeColors.arcOgle, AppThemeColors.arcOgle),
                    (.ikindi, aIkindi, aAksam, AppThemeColors.arcIkindi, AppThemeColors.arcImsak),
                    (.aksam, aAksam, aYatsi, AppThemeColors.arcAksam, AppThemeColors.arcAksam),
                    (.yatsi, aYatsi, aImsak + 360.0, AppThemeColors.arcYatsi, AppThemeColors.arcYatsi)
                ]

                // 2. Colored prayer arcs
                let inactiveAlpha = isLight ? 0.43 : 0.51
                for arc in arcs {
                    let isActive = (arc.kind == activeInfo.currentPrayer)
                    let arcPath = Path { p in
                        p.addArc(
                            center: center,
                            radius: radius,
                            startAngle: .degrees(arc.start),
                            endAngle: .degrees(arc.end),
                            clockwise: false
                        )
                    }
                    context.stroke(
                        arcPath,
                        with: .color(arc.color.opacity(isActive ? 0.92 : inactiveAlpha)),
                        style: StrokeStyle(lineWidth: isActive ? activeStroke : baseStroke, lineCap: .butt)
                    )
                }

                // 3. Outer 24 / 06 / 12 / 18 hour labels
                let hourLabels: [(text: String, deg: Double)] = [
                    ("24", -90.0),
                    ("06", 0.0),
                    ("12", 90.0),
                    ("18", 180.0)
                ]
                let labelR = radius + (baseStroke / 2.0) + (14.0 * dialScale)
                for item in hourLabels {
                    let rad = item.deg * .pi / 180.0
                    let pt = CGPoint(x: center.x + labelR * CGFloat(cos(rad)), y: center.y + labelR * CGFloat(sin(rad)))
                    let resolved = context.resolve(
                        Text(item.text)
                            .font(.system(size: 13.0 * dialScale, weight: .bold))
                            .foregroundColor(colors.subtleText)
                    )
                    context.draw(resolved, at: pt, anchor: .center)
                }

                // 4. Prayer boundary pins
                for arc in arcs {
                    let isActive = (arc.kind == activeInfo.currentPrayer)
                    let rad = arc.start * .pi / 180.0
                    let x = center.x + radius * CGFloat(cos(rad))
                    let y = center.y + radius * CGFloat(sin(rad))
                    let dotR = (isActive ? 5.5 : 4.0) * dialScale
                    let pinPath = Path(ellipseIn: CGRect(x: x - dotR, y: y - dotR, width: dotR * 2, height: dotR * 2))
                    context.fill(pinPath, with: .color(isActive ? .white : arc.pinColor))
                    context.stroke(pinPath, with: .color(.white), lineWidth: 1.5 * dialScale)
                }

                // 5. Live red time needle (emerging from behind center HUD circle)
                let cal = Calendar.current
                let now = Date()
                let nowMinutes = Double(cal.component(.hour, from: now) * 60 + cal.component(.minute, from: now)) + Double(cal.component(.second, from: now)) / 60.0
                let nowAngle = (nowMinutes / 1440.0) * 360.0 - 90.0
                let nowRad = nowAngle * .pi / 180.0

                let tipR = radius + (baseStroke / 2.0) + (3.0 * dialScale)
                let needleEnd = CGPoint(x: center.x + tipR * CGFloat(cos(nowRad)), y: center.y + tipR * CGFloat(sin(nowRad)))

                let needlePath = Path { p in
                    p.move(to: center)
                    p.addLine(to: needleEnd)
                }
                context.stroke(
                    needlePath,
                    with: .color(AppThemeColors.needleRed),
                    style: StrokeStyle(lineWidth: 2.6 * dialScale, lineCap: .round)
                )

                let tipDotR = 4.8 * dialScale
                let tipPath = Path(ellipseIn: CGRect(x: needleEnd.x - tipDotR, y: needleEnd.y - tipDotR, width: tipDotR * 2, height: tipDotR * 2))
                context.fill(tipPath, with: .color(AppThemeColors.needleRed))
                context.stroke(tipPath, with: .color(.white), lineWidth: 1.8 * dialScale)

                // 6. Center radial-gradient HUD circle
                let hudR = radius * 0.63
                let hudRect = CGRect(x: center.x - hudR, y: center.y - hudR, width: hudR * 2, height: hudR * 2)
                let hudPath = Path(ellipseIn: hudRect)
                let hudGradient = isLight
                    ? Gradient(colors: [Color(hex: 0xF0F9FF), Color(hex: 0xE0F2FE)])
                    : Gradient(colors: [Color(hex: 0x1E293B, alpha: 0.98), Color(hex: 0x0F172A)])
                context.fill(
                    hudPath,
                    with: .radialGradient(hudGradient, center: center, startRadius: 2, endRadius: hudR)
                )
                context.stroke(
                    hudPath,
                    with: .color(isLight ? Color(hex: 0xBAE6FD) : Color(hex: 0x475569, alpha: 0.7)),
                    lineWidth: 1.5
                )
            }
            .frame(width: dialSize, height: dialSize)

            // Center next-prayer label & bold countdown scaled to inner HUD circle
            VStack(spacing: 3 * dialScale) {
                Text(activeInfo.nextPrayer.remainingSuffix)
                    .font(.system(size: 13.5 * dialScale, weight: .medium))
                    .foregroundColor(colors.subtleText)
                    .multilineTextAlignment(.center)
                    .lineLimit(1)
                    .minimumScaleFactor(0.72)

                Text(activeInfo.remainingFormatted)
                    .font(.system(size: 28.0 * dialScale, weight: .bold, design: .rounded))
                    .foregroundColor(colors.countdownColor)
                    .lineLimit(1)
                    .minimumScaleFactor(0.72)
            }
            .frame(width: dialSize * 0.54)
        }
    }
}
