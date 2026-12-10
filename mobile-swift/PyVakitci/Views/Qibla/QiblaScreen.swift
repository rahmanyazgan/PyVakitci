import SwiftUI

public struct QiblaScreen: View {
    @ObservedObject private var loc = LocalizationManager.shared
    public let heading: Double
    public let relativeQiblaAngle: Double
    public let isAligned: Bool
    public let hasGps: Bool
    public let latitude: Double
    public let longitude: Double
    public let locationName: String
    public let colors: AppThemeColors
    public let onRefreshLocation: () -> Void

    public init(
        heading: Double,
        relativeQiblaAngle: Double,
        isAligned: Bool,
        hasGps: Bool,
        latitude: Double,
        longitude: Double,
        locationName: String,
        colors: AppThemeColors,
        onRefreshLocation: @escaping () -> Void
    ) {
        self.heading = heading
        self.relativeQiblaAngle = relativeQiblaAngle
        self.isAligned = isAligned
        self.hasGps = hasGps
        self.latitude = latitude
        self.longitude = longitude
        self.locationName = locationName
        self.colors = colors
        self.onRefreshLocation = onRefreshLocation
    }

    private let alignedGreen = Color(hex: 0x2E7D32)

    public var body: some View {
        GeometryReader { proxy in
            let viewportHeight = max(proxy.size.height, 560)
            let uiScale = min(1.65, max(1.0, min(proxy.size.width / 340.0, viewportHeight / 560.0)))

            ScrollView(showsIndicators: false) {
                VStack(spacing: 12) {
                    // Header Location Card
                    VStack(spacing: 6) {
                        HStack(alignment: .center, spacing: 8) {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(loc.tr("q_title"))
                                    .font(.system(size: 20.0 * uiScale, weight: .bold))
                                    .foregroundColor(colors.text)
                                    .lineLimit(1)
                                    .minimumScaleFactor(0.75)

                                Text(locationName)
                                    .font(.system(size: 15.0 * uiScale))
                                    .foregroundColor(colors.text.opacity(0.65))
                                    .lineLimit(1)
                                    .minimumScaleFactor(0.75)
                            }

                            Spacer(minLength: 8)

                            HStack(spacing: 6) {
                                Image(systemName: hasGps ? "location.fill" : "location")
                                    .font(.system(size: 17.0 * uiScale))
                                    .foregroundColor(hasGps ? alignedGreen : colors.primary)

                                Text(hasGps ? loc.tr("q_live_gps") : loc.tr("q_saved_loc"))
                                    .font(.system(size: 13.0 * uiScale, weight: .semibold))
                                    .foregroundColor(hasGps ? alignedGreen : colors.primary)
                                    .lineLimit(1)
                            }
                        }

                        Text(loc.f("q_coord", latitude, longitude))
                            .font(.system(size: 12.5 * uiScale))
                            .foregroundColor(colors.text.opacity(0.55))
                            .lineLimit(1)
                            .minimumScaleFactor(0.75)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(14.0 * uiScale)
                    .background(colors.surface)
                    .cornerRadius(16)
                    .shadow(color: Color.black.opacity(0.03), radius: 3, y: 1)

                    // Aligned Status Banner
                    if isAligned {
                        HStack {
                            Text(loc.tr("q_banner"))
                                .font(.system(size: 16.0 * uiScale, weight: .bold))
                                .foregroundColor(.white)
                                .lineLimit(1)
                                .minimumScaleFactor(0.75)
                        }
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 9.0 * uiScale)
                        .padding(.horizontal, 12)
                        .background(alignedGreen)
                        .cornerRadius(12)
                        .padding(.horizontal, 8)
                        .transition(.scale)
                    }

                    // Responsive Compass filling available middle space (up to 460pt on iPad)
                    GeometryReader { compassGeo in
                        let compassSize = min(460.0, max(200.0, min(compassGeo.size.width, compassGeo.size.height)))
                        let cs = min(1.7, max(0.85, compassSize / 280.0))

                        compassView(size: compassSize, cs: cs)
                            .frame(width: compassGeo.size.width, height: compassGeo.size.height)
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)

                    // Angle & Guidance Card
                    VStack(spacing: 6) {
                        Text(isAligned ? loc.tr("q_on_dir") : loc.f("q_angle", Int(relativeQiblaAngle)))
                            .font(.system(size: 23.0 * uiScale, weight: .heavy))
                            .foregroundColor(isAligned ? alignedGreen : colors.text)
                            .lineLimit(1)
                            .minimumScaleFactor(0.75)

                        Text(isAligned ? loc.tr("q_desc_aligned") : loc.tr("q_desc_turn"))
                            .font(.system(size: 14.5 * uiScale))
                            .foregroundColor(colors.text.opacity(0.72))
                            .multilineTextAlignment(.center)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(14.0 * uiScale)
                    .background(isAligned ? Color(hex: 0xE8F5E9) : colors.surface)
                    .cornerRadius(16)
                    .shadow(color: Color.black.opacity(0.03), radius: 3, y: 1)

                    // Refresh GPS Button
                    Button(action: onRefreshLocation) {
                        HStack(spacing: 8) {
                            Image(systemName: "location.fill")
                                .font(.system(size: 16.0 * uiScale))
                            Text(loc.tr("q_verify_gps"))
                                .font(.system(size: 15.5 * uiScale, weight: .semibold))
                        }
                        .foregroundColor(colors.primary)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10.0 * uiScale)
                        .background(colors.surface)
                        .cornerRadius(12)
                        .overlay(RoundedRectangle(cornerRadius: 12).stroke(colors.cardBorder, lineWidth: 1))
                    }
                }
                .padding(16)
                .frame(width: proxy.size.width, height: viewportHeight)
            }
        }
        .background(colors.background.ignoresSafeArea())
    }

    private func compassView(size compassSize: CGFloat, cs: CGFloat) -> some View {
        let radius = (compassSize / 2.0) - (18.0 * cs)
        let needleLen = max(24.0, radius - (42.0 * cs))

        return ZStack {
            // Outer ring, ticks & rotating N / E / S / W cardinal letters
            Canvas { context, size in
                let center = CGPoint(x: size.width / 2.0, y: size.height / 2.0)
                let ringRect = CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2)
                let ringPath = Path(ellipseIn: ringRect)

                context.fill(ringPath, with: .color(colors.surface))
                context.stroke(
                    ringPath,
                    with: .color(isAligned ? alignedGreen : colors.cardBorder),
                    lineWidth: (isAligned ? 4.0 : 2.5) * cs
                )

                // Compass Rose Ticks (rotates with device heading)
                for i in stride(from: 0, to: 360, by: 30) {
                    let rad = (Double(i) - heading - 90.0) * .pi / 180.0
                    let tickLen = (i % 90 == 0 ? 14.0 : 8.0) * cs
                    let start = CGPoint(
                        x: center.x + (radius - tickLen) * CGFloat(cos(rad)),
                        y: center.y + (radius - tickLen) * CGFloat(sin(rad))
                    )
                    let end = CGPoint(
                        x: center.x + radius * CGFloat(cos(rad)),
                        y: center.y + radius * CGFloat(sin(rad))
                    )
                    let tickPath = Path { p in
                        p.move(to: start)
                        p.addLine(to: end)
                    }
                    context.stroke(
                        tickPath,
                        with: .color(i == 0 ? Color(hex: 0xE53935) : colors.text.opacity(0.35)),
                        style: StrokeStyle(lineWidth: (i == 0 ? 3.5 : 1.5) * cs, lineCap: .round)
                    )
                }

                // Rotating Bold Cardinal Letters N / E / S / W inside ring
                let cardinals: [(deg: Double, letter: String)] = [
                    (0, "N"), (90, "E"), (180, "S"), (270, "W")
                ]
                let labelRadius = radius - (28.0 * cs)
                for item in cardinals {
                    let rad = (item.deg - heading - 90.0) * .pi / 180.0
                    let pt = CGPoint(
                        x: center.x + labelRadius * CGFloat(cos(rad)),
                        y: center.y + labelRadius * CGFloat(sin(rad))
                    )
                    let resolved = context.resolve(
                        Text(item.letter)
                            .font(.system(size: 15.0 * cs, weight: .heavy))
                            .foregroundColor(item.deg == 0 ? Color(hex: 0xE53935) : colors.text.opacity(0.78))
                    )
                    context.draw(resolved, at: pt, anchor: .center)
                }
            }
            .frame(width: compassSize, height: compassSize)

            // Kaaba Direction Needle (points directly to Kaaba in real world)
            ZStack {
                RoundedRectangle(cornerRadius: 2.25 * cs)
                    .fill(isAligned ? alignedGreen : Color(hex: 0xFFB300))
                    .frame(width: 4.5 * cs, height: needleLen)
                    .offset(y: -needleLen / 2.0)

                Circle()
                    .fill(isAligned ? alignedGreen : Color(hex: 0x2E7D32))
                    .frame(width: 22.0 * cs, height: 22.0 * cs)
                    .overlay(
                        Circle()
                            .fill(Color(hex: 0xFFD700))
                            .frame(width: 12.0 * cs, height: 12.0 * cs)
                    )
                    .offset(y: -needleLen)
            }
            .rotationEffect(.degrees(relativeQiblaAngle))
            .animation(.easeOut(duration: 0.15), value: relativeQiblaAngle)

            // Center Pivot Pin
            Circle()
                .fill(isAligned ? alignedGreen : colors.primary)
                .frame(width: 14.0 * cs, height: 14.0 * cs)
        }
        .frame(width: compassSize, height: compassSize)
    }
}
