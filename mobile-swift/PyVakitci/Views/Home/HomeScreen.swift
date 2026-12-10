import SwiftUI

private struct SkyPalette {
    let bgTop: Color
    let bgMid: Color
    let bgBottom: Color
    let glass: Color
    let outerBorder: Color
    let glassBorder: Color
    let heroBorder: Color
    let cardBorder: Color
    let accent: Color

    static func forTheme(_ themeKey: String) -> SkyPalette {
        switch themeKey.lowercased() {
        case "zumrut":
            return SkyPalette(
                bgTop: Color(red: 5/255, green: 20/255, blue: 15/255),
                bgMid: Color(red: 9/255, green: 48/255, blue: 36/255),
                bgBottom: Color(red: 14/255, green: 70/255, blue: 52/255),
                glass: Color(red: 6/255, green: 30/255, blue: 22/255),
                outerBorder: Color(red: 28/255, green: 92/255, blue: 70/255),
                glassBorder: Color(red: 52/255, green: 211/255, blue: 153/255, opacity: 0.30),
                heroBorder: Color(red: 52/255, green: 211/255, blue: 153/255, opacity: 0.40),
                cardBorder: Color(red: 52/255, green: 211/255, blue: 153/255, opacity: 0.22),
                accent: Color(red: 52/255, green: 211/255, blue: 153/255)
            )
        case "kehribar":
            return SkyPalette(
                bgTop: Color(red: 18/255, green: 13/255, blue: 10/255),
                bgMid: Color(red: 44/255, green: 28/255, blue: 18/255),
                bgBottom: Color(red: 64/255, green: 38/255, blue: 20/255),
                glass: Color(red: 30/255, green: 20/255, blue: 14/255),
                outerBorder: Color(red: 120/255, green: 53/255, blue: 15/255),
                glassBorder: Color(red: 251/255, green: 191/255, blue: 36/255, opacity: 0.28),
                heroBorder: Color(red: 251/255, green: 191/255, blue: 36/255, opacity: 0.38),
                cardBorder: Color(red: 251/255, green: 191/255, blue: 36/255, opacity: 0.20),
                accent: Color(red: 245/255, green: 158/255, blue: 11/255)
            )
        case "koyu":
            return SkyPalette(
                bgTop: Color(red: 15/255, green: 15/255, blue: 20/255),
                bgMid: Color(red: 26/255, green: 27/255, blue: 36/255),
                bgBottom: Color(red: 38/255, green: 40/255, blue: 50/255),
                glass: Color(red: 22/255, green: 22/255, blue: 28/255),
                outerBorder: Color(red: 56/255, green: 56/255, blue: 68/255),
                glassBorder: Color(red: 148/255, green: 163/255, blue: 184/255, opacity: 0.26),
                heroBorder: Color(red: 148/255, green: 163/255, blue: 184/255, opacity: 0.36),
                cardBorder: Color(red: 148/255, green: 163/255, blue: 184/255, opacity: 0.19),
                accent: Color(red: 96/255, green: 165/255, blue: 250/255)
            )
        case "gece_mavisi":
            return SkyPalette(
                bgTop: Color(red: 11/255, green: 15/255, blue: 25/255),
                bgMid: Color(red: 23/255, green: 37/255, blue: 84/255),
                bgBottom: Color(red: 30/255, green: 27/255, blue: 75/255),
                glass: Color(red: 15/255, green: 23/255, blue: 42/255),
                outerBorder: Color(red: 30/255, green: 58/255, blue: 138/255),
                glassBorder: Color(red: 56/255, green: 189/255, blue: 248/255, opacity: 0.28),
                heroBorder: Color(red: 56/255, green: 189/255, blue: 248/255, opacity: 0.38),
                cardBorder: Color(red: 56/255, green: 189/255, blue: 248/255, opacity: 0.20),
                accent: Color(red: 56/255, green: 189/255, blue: 248/255)
            )
        default:
            return SkyPalette(
                bgTop: Color(red: 11/255, green: 15/255, blue: 25/255),
                bgMid: Color(red: 23/255, green: 37/255, blue: 84/255),
                bgBottom: Color(red: 30/255, green: 27/255, blue: 75/255),
                glass: Color(red: 15/255, green: 23/255, blue: 42/255),
                outerBorder: Color.white.opacity(0.12),
                glassBorder: Color.white.opacity(0.24),
                heroBorder: Color.white.opacity(0.32),
                cardBorder: Color.white.opacity(0.18),
                accent: Color(hex: 0xFBBF24)
            )
        }
    }
}

public struct HomeScreen: View {
    @ObservedObject private var loc = LocalizationManager.shared
    public let prayerTimes: PrayerTimes
    public let activeInfo: ActivePrayerInfo
    public let location: SelectedLocation
    public let currentTimeStr: String
    public let interfaceMode: String
    public let colors: AppThemeColors

    public init(prayerTimes: PrayerTimes, activeInfo: ActivePrayerInfo, location: SelectedLocation, currentTimeStr: String, interfaceMode: String, colors: AppThemeColors) {
        self.prayerTimes = prayerTimes
        self.activeInfo = activeInfo
        self.location = location
        self.currentTimeStr = currentTimeStr
        self.interfaceMode = interfaceMode
        self.colors = colors
    }

    private var topLocationLine: String {
        if !location.cityName.isEmpty && location.cityName.caseInsensitiveCompare(location.districtName) != .orderedSame {
            return "\(location.countryName) • \(location.cityName)"
        }
        return location.countryName
    }

    private var primaryLocationTitle: String {
        location.districtName.isEmpty ? location.cityName : location.districtName
    }

    private var displayedHijriDate: String {
        let trimmed = prayerTimes.hijriDate.trimmingCharacters(in: .whitespacesAndNewlines)
        if !trimmed.isEmpty {
            return Calverter.localizeHijriDate(trimmed, language: loc.currentLanguage)
        }
        let targetDate = TimeUtil.parseDate(prayerTimes.date) ?? Date()
        return Calverter.getHijriDate(date: targetDate, language: loc.currentLanguage)
    }

    public var body: some View {
        let displayDate = TimeUtil.getDisplayDate(locale: loc.currentLocale)

        GeometryReader { proxy in
            let viewportHeight = max(proxy.size.height, 560)
            let uiScale = min(1.65, max(1.0, min(proxy.size.width / 340.0, viewportHeight / 560.0)))

            ScrollView(showsIndicators: false) {
                VStack(spacing: 10) {
                    Group {
                        switch interfaceMode.lowercased() {
                        case "gokyuzu":
                            skyGlassModeView(displayDate: displayDate, uiScale: uiScale)
                        case "kartlar", "modern":
                            modernCardsModeView(displayDate: displayDate, uiScale: uiScale)
                        case "klasik":
                            classicModeView(displayDate: displayDate, uiScale: uiScale)
                        default:
                            clockDialModeView(
                                displayDate: displayDate,
                                uiScale: uiScale,
                                viewportHeight: viewportHeight
                            )
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)

                    Text(loc.tr("h_source"))
                        .font(.system(size: 12.0 * uiScale))
                        .foregroundColor(colors.subtleText.opacity(0.75))
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)
                        .frame(maxWidth: .infinity, alignment: .center)
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 10)
                .frame(width: proxy.size.width, height: viewportHeight)
            }
        }
        .background(colors.background.ignoresSafeArea())
    }

    // MARK: - Shared Header
    private func desktopHeader(displayDate: String, uiScale: CGFloat) -> some View {
        HStack(alignment: .top, spacing: 8) {
            VStack(alignment: .leading, spacing: 2) {
                Text(topLocationLine)
                    .font(.system(size: 12.5 * uiScale, weight: .bold))
                    .foregroundColor(colors.subtleText)
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)

                Text(primaryLocationTitle)
                    .font(.system(size: 23.0 * uiScale, weight: .heavy))
                    .foregroundColor(colors.text)
                    .lineLimit(1)
                    .minimumScaleFactor(0.72)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            VStack(alignment: .trailing, spacing: 2) {
                Text(displayDate)
                    .font(.system(size: 12.5 * uiScale))
                    .foregroundColor(colors.subtleText)
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)

                Text(displayedHijriDate)
                    .font(.system(size: 12.5 * uiScale))
                    .foregroundColor(colors.subtleText)
                    .lineLimit(1)
                    .minimumScaleFactor(0.75)

                Text(currentTimeStr)
                    .font(.system(size: 14.5 * uiScale, weight: .bold, design: .monospaced))
                    .foregroundColor(colors.text)
                    .lineLimit(1)
            }
        }
    }

    // MARK: - 1. Clock Dial Mode ("saat")
    private func clockDialModeView(displayDate: String, uiScale: CGFloat, viewportHeight: CGFloat) -> some View {
        let gridHeight = max(136, min(260, viewportHeight * 0.27))

        return VStack(spacing: 10) {
            desktopHeader(displayDate: displayDate, uiScale: uiScale)

            GeometryReader { dialGeo in
                let dialSize = max(190, min(dialGeo.size.width, dialGeo.size.height))
                PrayerClockDial(
                    prayerTimes: prayerTimes,
                    activeInfo: activeInfo,
                    colors: colors,
                    dialSize: dialSize
                )
                .frame(width: dialGeo.size.width, height: dialGeo.size.height)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)

            PrayerGrid(
                times: prayerTimes.asList,
                activePrayer: activeInfo.currentPrayer,
                colors: colors,
                expandCards: true
            )
            .frame(height: gridHeight)
        }
        .padding(14)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(colors.surface)
        .cornerRadius(14)
        .overlay(
            RoundedRectangle(cornerRadius: 14)
                .stroke(colors.cardBorder, lineWidth: 1)
        )
    }

    // MARK: - 2. Sky Glass Cards Mode ("gokyuzu")
    private func skyGlassModeView(displayDate: String, uiScale: CGFloat) -> some View {
        let pal = SkyPalette.forTheme(colors.themeKey)
        let isNight = [PrayerKind.yatsi, .imsak, .aksam].contains(activeInfo.currentPrayer)
        let times = prayerTimes.asList

        return ZStack {
            LinearGradient(
                colors: [pal.bgTop, pal.bgMid, pal.bgBottom],
                startPoint: .top,
                endPoint: .bottom
            )

            // Decorative sky stars + crescent moon (night) or sun halo (day)
            Canvas { context, size in
                if isNight {
                    let stars: [(CGFloat, CGFloat)] = [
                        (0.12, 0.08), (0.28, 0.05), (0.45, 0.11), (0.63, 0.06),
                        (0.76, 0.14), (0.18, 0.19), (0.37, 0.22), (0.56, 0.18),
                        (0.88, 0.25), (0.08, 0.30), (0.69, 0.31), (0.92, 0.09)
                    ]
                    for (idx, pos) in stars.enumerated() {
                        let r: CGFloat = (idx % 3 == 0) ? 2.2 : 1.4
                        let pt = CGPoint(x: size.width * pos.0, y: size.height * pos.1)
                        let starPath = Path(ellipseIn: CGRect(x: pt.x - r, y: pt.y - r, width: r * 2, height: r * 2))
                        context.fill(starPath, with: .color(Color.white.opacity(idx % 2 == 0 ? 0.75 : 0.45)))
                    }
                    let mx = size.width - 36
                    let my: CGFloat = 38
                    let moonPath = Path(ellipseIn: CGRect(x: mx - 15, y: my - 15, width: 30, height: 30))
                    context.fill(moonPath, with: .color(Color(hex: 0xFEF08A, alpha: 0.94)))
                    let cutPath = Path(ellipseIn: CGRect(x: mx - 21, y: my - 19, width: 28, height: 28))
                    context.fill(cutPath, with: .color(pal.bgTop))
                } else {
                    let sx = size.width - 36
                    let sy: CGFloat = 38
                    let halo = Path(ellipseIn: CGRect(x: sx - 26, y: sy - 26, width: 52, height: 52))
                    context.fill(halo, with: .color(Color(hex: 0xFEF08A, alpha: 0.20)))
                    let sun = Path(ellipseIn: CGRect(x: sx - 14, y: sy - 14, width: 28, height: 28))
                    context.fill(sun, with: .color(Color(hex: 0xFDE047, alpha: 0.86)))
                }
            }

            VStack(alignment: .leading, spacing: 12) {
                // Top location glass capsule
                VStack(alignment: .leading, spacing: 2) {
                    Text(topLocationLine)
                        .font(.system(size: 12.5 * uiScale, weight: .bold))
                        .foregroundColor(Color(hex: 0xE2E8F0))
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)

                    Text(primaryLocationTitle)
                        .font(.system(size: 22.0 * uiScale, weight: .heavy))
                        .foregroundColor(.white)
                        .lineLimit(1)
                        .minimumScaleFactor(0.72)
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 10)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(pal.glass.opacity(0.58))
                .cornerRadius(10)
                .overlay(
                    RoundedRectangle(cornerRadius: 10)
                        .stroke(pal.glassBorder, lineWidth: 1)
                )
                .padding(.trailing, 54)

                // Center hero glass card
                VStack(spacing: 12) {
                    HStack(alignment: .center) {
                        Text(currentTimeStr)
                            .font(.system(size: 34.0 * uiScale, weight: .bold, design: .rounded))
                            .foregroundColor(.white)
                            .lineLimit(1)
                            .minimumScaleFactor(0.7)

                        Spacer(minLength: 8)

                        VStack(alignment: .trailing, spacing: 2) {
                            Text(activeInfo.nextPrayer.remainingSuffix)
                                .font(.system(size: 14.0 * uiScale))
                                .foregroundColor(Color(hex: 0xCBD5E1))
                                .lineLimit(1)
                                .minimumScaleFactor(0.72)

                            Text(activeInfo.remainingFormatted)
                                .font(.system(size: 30.0 * uiScale, weight: .bold, design: .rounded))
                                .foregroundColor(Color(hex: 0xFBBF24))
                                .lineLimit(1)
                                .minimumScaleFactor(0.7)
                        }
                    }

                    Text("\(displayDate)  •  \(displayedHijriDate)")
                        .font(.system(size: 13.5 * uiScale))
                        .foregroundColor(Color(hex: 0xE2E8F0, alpha: 0.72))
                        .lineLimit(1)
                        .minimumScaleFactor(0.72)
                        .frame(maxWidth: .infinity, alignment: .center)
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 14)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(pal.glass.opacity(0.70))
                .cornerRadius(12)
                .overlay(
                    RoundedRectangle(cornerRadius: 12)
                        .stroke(pal.heroBorder, lineWidth: 1.2)
                )

                // Bottom 2x3 glass prayer cards
                VStack(spacing: 10) {
                    ForEach(0..<2, id: \.self) { rowIdx in
                        let rowItems = rowIdx == 0 ? Array(times.prefix(3)) : Array(times.suffix(3))
                        HStack(spacing: 8) {
                            ForEach(rowItems, id: \.name) { item in
                                let isActive = isMatchingPrayer(item.name, activeInfo.currentPrayer)
                                VStack(spacing: 6) {
                                    Text(loc.localizedPrayerName(from: item.name))
                                        .font(.system(size: 15.5 * uiScale, weight: isActive ? .bold : .medium))
                                        .foregroundColor(isActive ? pal.accent : Color(hex: 0xCBD5E1))
                                        .lineLimit(1)
                                        .minimumScaleFactor(0.7)

                                    Text(item.time)
                                        .font(.system(size: 23.0 * uiScale, weight: .bold, design: .rounded))
                                        .foregroundColor(.white)
                                        .lineLimit(1)
                                        .minimumScaleFactor(0.7)
                                }
                                .padding(.vertical, 10)
                                .padding(.horizontal, 6)
                                .frame(maxWidth: .infinity, maxHeight: .infinity)
                                .background(pal.glass.opacity(isActive ? 0.88 : 0.58))
                                .cornerRadius(12)
                                .overlay(
                                    RoundedRectangle(cornerRadius: 12)
                                        .stroke(isActive ? pal.accent : pal.cardBorder, lineWidth: isActive ? 2.0 : 1.0)
                                )
                            }
                        }
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
            }
            .padding(14)
        }
        .cornerRadius(16)
        .overlay(
            RoundedRectangle(cornerRadius: 16)
                .stroke(pal.outerBorder, lineWidth: 1.2)
        )
    }

    // MARK: - 3. Modern Cards Mode ("kartlar")
    private func modernCardsModeView(displayDate: String, uiScale: CGFloat) -> some View {
        let heroColors = colors.isDark
            ? [colors.activeCardBg, colors.surface]
            : [Color(hex: 0xEFF6FF), Color(hex: 0xE0F2FE)]
        let heroBorder = colors.isDark ? colors.activeCardBorder : Color(hex: 0xBAE6FD)

        return VStack(spacing: 10) {
            desktopHeader(displayDate: displayDate, uiScale: uiScale)
                .padding(14)
                .background(colors.surface)
                .cornerRadius(12)
                .overlay(
                    RoundedRectangle(cornerRadius: 12)
                        .stroke(colors.cardBorder, lineWidth: 1)
                )

            HStack(alignment: .center, spacing: 8) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(loc.f("h_time_of", activeInfo.currentPrayer.localizedName.uppercased(with: loc.currentLocale)))
                        .font(.system(size: 15.5 * uiScale, weight: .bold))
                        .foregroundColor(colors.primary)
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)

                    Text(activeInfo.nextPrayer.remainingSuffix)
                        .font(.system(size: 13.5 * uiScale))
                        .foregroundColor(colors.subtleText)
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                Text(activeInfo.remainingFormatted)
                    .font(.system(size: 30.0 * uiScale, weight: .bold, design: .rounded))
                    .foregroundColor(colors.countdownColor)
                    .lineLimit(1)
                    .minimumScaleFactor(0.72)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 16)
            .background(
                LinearGradient(colors: heroColors, startPoint: .topLeading, endPoint: .bottomTrailing)
            )
            .cornerRadius(12)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(heroBorder, lineWidth: 1)
            )

            VStack(spacing: 8) {
                ForEach(prayerTimes.asList, id: \.name) { item in
                    let isActive = isMatchingPrayer(item.name, activeInfo.currentPrayer)
                    HStack {
                        HStack(spacing: 8) {
                            Text(loc.localizedPrayerName(from: item.name))
                                .font(.system(size: 18.5 * uiScale, weight: isActive ? .bold : .medium))
                                .foregroundColor(isActive ? colors.activeCardBorder : colors.text)
                                .lineLimit(1)
                                .minimumScaleFactor(0.75)

                            if isActive {
                                Text("●")
                                    .font(.system(size: 9.0 * uiScale))
                                    .foregroundColor(.white)
                                    .padding(.horizontal, 6)
                                    .padding(.vertical, 2)
                                    .background(colors.activeCardBorder)
                                    .cornerRadius(4)
                            }
                        }

                        Spacer()

                        Text(item.time)
                            .font(.system(size: 22.0 * uiScale, weight: .bold, design: .rounded))
                            .foregroundColor(isActive ? colors.activeTimeColor : colors.text)
                            .lineLimit(1)
                            .minimumScaleFactor(0.75)
                    }
                    .padding(.horizontal, 16)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(isActive ? colors.activeCardBg : colors.surface)
                    .cornerRadius(9)
                    .overlay(
                        RoundedRectangle(cornerRadius: 9)
                            .stroke(isActive ? colors.activeCardBorder : colors.cardBorder, lineWidth: isActive ? 1.6 : 1)
                    )
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
    }

    // MARK: - 4. Classic Mode ("klasik")
    private func classicModeView(displayDate: String, uiScale: CGFloat) -> some View {
        let times = prayerTimes.asList

        return VStack(spacing: 10) {
            desktopHeader(displayDate: displayDate, uiScale: uiScale)
                .padding(14)
                .background(colors.surface)
                .cornerRadius(10)
                .overlay(
                    RoundedRectangle(cornerRadius: 10)
                        .stroke(colors.cardBorder, lineWidth: 1)
                )

            HStack(alignment: .center, spacing: 8) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(loc.f("h_time_of", activeInfo.currentPrayer.localizedName.uppercased(with: loc.currentLocale)))
                        .font(.system(size: 15.5 * uiScale, weight: .bold))
                        .foregroundColor(colors.primary)
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)

                    Text(activeInfo.nextPrayer.remainingSuffix)
                        .font(.system(size: 13.0 * uiScale))
                        .foregroundColor(colors.subtleText)
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                Text(activeInfo.remainingFormatted)
                    .font(.system(size: 28.0 * uiScale, weight: .bold, design: .rounded))
                    .foregroundColor(colors.countdownColor)
                    .lineLimit(1)
                    .minimumScaleFactor(0.72)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 14)
            .background(colors.activeCardBg)
            .cornerRadius(10)
            .overlay(
                RoundedRectangle(cornerRadius: 10)
                    .stroke(colors.activeCardBorder, lineWidth: 1)
            )

            VStack(spacing: 0) {
                ForEach(Array(times.enumerated()), id: \.element.name) { idx, item in
                    let isActive = isMatchingPrayer(item.name, activeInfo.currentPrayer)
                    HStack {
                        Text(loc.localizedPrayerName(from: item.name))
                            .font(.system(size: 18.5 * uiScale, weight: isActive ? .bold : .regular))
                            .foregroundColor(isActive ? colors.activeCardBorder : colors.text)
                            .lineLimit(1)
                            .minimumScaleFactor(0.75)

                        Spacer()

                        Text(item.time)
                            .font(.system(size: 22.0 * uiScale, weight: .bold, design: .monospaced))
                            .foregroundColor(isActive ? colors.activeTimeColor : colors.text)
                            .lineLimit(1)
                            .minimumScaleFactor(0.75)
                    }
                    .padding(.horizontal, 16)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    .background(isActive ? colors.activeCardBg : Color.clear)

                    if idx < times.count - 1 {
                        Divider().background(colors.cardBorder)
                    }
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(colors.surface)
            .cornerRadius(10)
            .overlay(
                RoundedRectangle(cornerRadius: 10)
                    .stroke(colors.cardBorder, lineWidth: 1)
            )
        }
    }
}
