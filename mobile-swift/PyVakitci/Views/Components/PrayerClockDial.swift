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

        ZStack {
            Canvas { context, size in
                let center = CGPoint(x: size.width / 2.0, y: size.height / 2.0)
                let radius = (min(size.width, size.height) / 2.0) - 30.0
                let strokeWidth: CGFloat = 14.0

                // Background track
                let trackColor = isLight
                    ? Color(hex: 0xCBD5E1, alpha: 0.45)
                    : Color(hex: 0x475569, alpha: 0.38)
                let trackPath = Path { p in
                    p.addArc(center: center, radius: radius, startAngle: .degrees(0), endAngle: .degrees(360), clockwise: false)
                }
                context.stroke(trackPath, with: .color(trackColor), lineWidth: strokeWidth)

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

                let arcs: [(kind: PrayerKind, start: Double, end: Double, color: Color)] = [
                    (.imsak, aImsak, aGunes, AppThemeColors.arcImsak),
                    (.gunes, aGunes, aOgle, AppThemeColors.arcGunes),
                    (.ogle, aOgle, aIkindi, AppThemeColors.arcOgle),
                    (.ikindi, aIkindi, aAksam, AppThemeColors.arcIkindi),
                    (.aksam, aAksam, aYatsi, AppThemeColors.arcAksam),
                    (.yatsi, aYatsi, aImsak + 360.0, AppThemeColors.arcYatsi)
                ]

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
                        with: .color(arc.color.opacity(isActive ? 1.0 : inactiveAlpha)),
                        style: StrokeStyle(lineWidth: isActive ? strokeWidth + 2.0 : strokeWidth, lineCap: .butt)
                    )
                }

                // Colored prayer boundary pins
                let pins: [(angle: Double, color: Color)] = [
                    (aImsak, AppThemeColors.arcImsak),
                    (aGunes, AppThemeColors.arcGunes),
                    (aOgle, AppThemeColors.arcOgle),
                    (aIkindi, AppThemeColors.arcIkindi),
                    (aAksam, AppThemeColors.arcAksam),
                    (aYatsi, AppThemeColors.arcYatsi)
                ]
                for pin in pins {
                    let rad = pin.angle * .pi / 180.0
                    let x = center.x + radius * CGFloat(cos(rad))
                    let y = center.y + radius * CGFloat(sin(rad))
                    let halo = Path(ellipseIn: CGRect(x: x - 5, y: y - 5, width: 10, height: 10))
                    context.fill(halo, with: .color(isLight ? .white : colors.surface))
                    let dot = Path(ellipseIn: CGRect(x: x - 3.2, y: y - 3.2, width: 6.4, height: 6.4))
                    context.fill(dot, with: .color(pin.color))
                }

                // Outer 24 / 06 / 12 / 18 hour labels
                let hourLabels: [(text: String, deg: Double)] = [
                    ("24", -90.0),
                    ("06", 0.0),
                    ("12", 90.0),
                    ("18", 180.0)
                ]
                let labelR = radius + (strokeWidth / 2.0) + 14.0
                for item in hourLabels {
                    let rad = item.deg * .pi / 180.0
                    let pt = CGPoint(x: center.x + labelR * CGFloat(cos(rad)), y: center.y + labelR * CGFloat(sin(rad)))
                    let resolved = context.resolve(
                        Text(item.text)
                            .font(.system(size: 11, weight: .bold))
                            .foregroundColor(colors.subtleText)
                    )
                    context.draw(resolved, at: pt, anchor: .center)
                }

                // Current time red needle (emerging from behind center HUD circle)
                let cal = Calendar.current
                let now = Date()
                let nowMinutes = Double(cal.component(.hour, from: now) * 60 + cal.component(.minute, from: now)) + Double(cal.component(.second, from: now)) / 60.0
                let nowAngle = (nowMinutes / 1440.0) * 360.0 - 90.0
                let nowRad = nowAngle * .pi / 180.0

                let outerR = radius + (strokeWidth / 2.0) + 6.0
                let needleEnd = CGPoint(x: center.x + outerR * CGFloat(cos(nowRad)), y: center.y + outerR * CGFloat(sin(nowRad)))

                let needlePath = Path { p in
                    p.move(to: center)
                    p.addLine(to: needleEnd)
                }
                context.stroke(needlePath, with: .color(AppThemeColors.needleRed), style: StrokeStyle(lineWidth: 2.6, lineCap: .round))

                let tipPath = Path(ellipseIn: CGRect(x: needleEnd.x - 4.5, y: needleEnd.y - 4.5, width: 9, height: 9))
                context.fill(tipPath, with: .color(AppThemeColors.needleRed))

                // Center radial-gradient HUD circle (covers needle base like desktop)
                let hudR = radius - (strokeWidth / 2.0) - 10.0
                let hudRect = CGRect(x: center.x - hudR, y: center.y - hudR, width: hudR * 2, height: hudR * 2)
                let hudPath = Path(ellipseIn: hudRect)
                let hudGradient = isLight
                    ? Gradient(colors: [Color.white, Color(hex: 0xE0F2FE)])
                    : Gradient(colors: [colors.surface, colors.activeCardBg])
                context.fill(
                    hudPath,
                    with: .radialGradient(hudGradient, center: center, startRadius: 4, endRadius: hudR)
                )
                context.stroke(
                    hudPath,
                    with: .color(isLight ? Color(hex: 0xBAE6FD) : colors.cardBorder),
                    lineWidth: 1.2
                )
            }
            .frame(width: dialSize, height: dialSize)

            // Center digital countdown (matches desktop layout)
            VStack(spacing: 4) {
                Text(activeInfo.nextPrayer.remainingSuffix)
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundColor(colors.subtleText)
                    .multilineTextAlignment(.center)
                    .lineLimit(2)

                Text(activeInfo.remainingFormatted)
                    .font(.system(size: 26, weight: .heavy, design: .rounded))
                    .foregroundColor(colors.countdownColor)
            }
            .frame(width: dialSize * 0.56)
        }
    }
}
