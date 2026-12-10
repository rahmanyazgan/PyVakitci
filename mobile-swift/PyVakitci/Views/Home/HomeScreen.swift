import SwiftUI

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

    private var displayedHijriDate: String {
        let trimmed = prayerTimes.hijriDate.trimmingCharacters(in: .whitespacesAndNewlines)
        if !trimmed.isEmpty {
            return Calverter.localizeHijriDate(trimmed, language: loc.currentLanguage)
        }
        let targetDate = TimeUtil.parseDate(prayerTimes.date) ?? Date()
        return Calverter.getHijriDate(date: targetDate, language: loc.currentLanguage)
    }

    private var minimumContentHeight: CGFloat {
        switch interfaceMode {
        case "gokyuzu": return 500
        case "kartlar": return 540
        case "klasik": return 480
        default: return 560
        }
    }

    public var body: some View {
        GeometryReader { proxy in
            let viewportHeight = max(proxy.size.height, minimumContentHeight)

            ScrollView(showsIndicators: false) {
                VStack(spacing: 10) {
                    // Desktop-matched main card container
                    VStack(spacing: 14) {
                        // Top Location & Date/Live Clock Header
                        HStack(alignment: .top) {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(topLocationLine)
                                    .font(.system(size: 11, weight: .bold))
                                    .foregroundColor(colors.subtleText)
                                    .lineLimit(1)

                                Text(location.districtName.isEmpty ? location.cityName : location.districtName)
                                    .font(.system(size: 20, weight: .bold))
                                    .foregroundColor(colors.text)
                                    .lineLimit(1)
                            }

                            Spacer(minLength: 8)

                            VStack(alignment: .trailing, spacing: 2) {
                                Text(TimeUtil.getDisplayDate(locale: loc.currentLocale))
                                    .font(.system(size: 12, weight: .semibold))
                                    .foregroundColor(colors.text)

                                Text(displayedHijriDate)
                                    .font(.system(size: 11))
                                    .foregroundColor(colors.subtleText)

                                Text(currentTimeStr)
                                    .font(.system(size: 12, weight: .bold, design: .monospaced))
                                    .foregroundColor(colors.subtleText)
                            }
                        }

                        // Mode-specific body (matches Python desktop PrayerVisuals.py 4 modes)
                        switch interfaceMode {
                        case "gokyuzu":
                            glassCardsModeView
                        case "kartlar":
                            modernCardsModeView
                        case "klasik":
                            classicModeView
                        default:
                            clockDialModeView(
                                availableWidth: proxy.size.width,
                                availableHeight: viewportHeight
                            )
                        }
                    }
                    .padding(14)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                    .background(colors.surface)
                    .cornerRadius(14)
                    .overlay(
                        RoundedRectangle(cornerRadius: 14)
                            .stroke(colors.cardBorder, lineWidth: 1)
                    )

                    // Footer Source
                    Text(loc.tr("h_source"))
                        .font(.system(size: 11))
                        .foregroundColor(colors.subtleText)
                        .frame(maxWidth: .infinity, alignment: .center)
                        .padding(.horizontal, 4)
                }
                .padding(.horizontal, 14)
                .padding(.top, 10)
                .padding(.bottom, 12)
                .frame(width: proxy.size.width, height: viewportHeight)
            }
        }
        .background(colors.background.ignoresSafeArea())
    }

    // MARK: - 1. Clock Dial Mode (Default)
    private func clockDialModeView(availableWidth: CGFloat, availableHeight: CGFloat) -> some View {
        let dialSize = max(180, min(availableWidth - 76, max(236, min(320, availableHeight * 0.43))))

        return VStack(spacing: 14) {
            Spacer(minLength: 4)

            PrayerClockDial(
                prayerTimes: prayerTimes,
                activeInfo: activeInfo,
                colors: colors,
                dialSize: dialSize
            )

            Spacer(minLength: 4)

            PrayerGrid(
                times: prayerTimes.asList,
                activePrayer: activeInfo.currentPrayer,
                colors: colors,
                expandCards: true
            )
            .frame(minHeight: 136, maxHeight: 210)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    // MARK: - 2. Glass Cards Mode (gokyuzu)
    private var glassCardsModeView: some View {
        let skyColors: [Color] = {
            switch colors.themeKey {
            case "zumrut": return [Color(hex: 0x064E3B), Color(hex: 0x047857)]
            case "kehribar": return [Color(hex: 0x451A03), Color(hex: 0x92400E)]
            case "koyu": return [Color(hex: 0x18181B), Color(hex: 0x27272A)]
            case "gece_mavisi": return [Color(hex: 0x0A192F), Color(hex: 0x1E3A8A)]
            default: return [Color(hex: 0x0284C7), Color(hex: 0x1D4ED8)]
            }
        }()

        return VStack(spacing: 14) {
            VStack(spacing: 6) {
                Text(loc.f("h_time_of", activeInfo.currentPrayer.localizedName.uppercased(with: loc.currentLocale)))
                    .font(.system(size: 12, weight: .bold))
                    .foregroundColor(.white.opacity(0.85))
                    .padding(.horizontal, 12)
                    .padding(.vertical, 4)
                    .background(Color.white.opacity(0.16))
                    .cornerRadius(12)

                Text(activeInfo.nextPrayer.remainingSuffix)
                    .font(.system(size: 14, weight: .medium))
                    .foregroundColor(.white.opacity(0.9))
                    .padding(.top, 2)

                Text(activeInfo.remainingFormatted)
                    .font(.system(size: 38, weight: .heavy, design: .rounded))
                    .foregroundColor(.white)
            }
            .padding(.vertical, 22)
            .frame(maxWidth: .infinity, minHeight: 170, maxHeight: .infinity)
            .background(
                LinearGradient(colors: skyColors, startPoint: .topLeading, endPoint: .bottomTrailing)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 14)
                    .stroke(Color.white.opacity(0.25), lineWidth: 1)
            )
            .cornerRadius(14)

            PrayerGrid(
                times: prayerTimes.asList,
                activePrayer: activeInfo.currentPrayer,
                colors: colors,
                expandCards: true
            )
            .frame(maxWidth: .infinity, minHeight: 156, maxHeight: .infinity)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    // MARK: - 3. Modern Cards Mode (kartlar)
    private var modernCardsModeView: some View {
        VStack(spacing: 12) {
            VStack(spacing: 4) {
                Text(loc.f("h_time_of", activeInfo.currentPrayer.localizedName.uppercased(with: loc.currentLocale)))
                    .font(.system(size: 13, weight: .bold))
                    .foregroundColor(colors.primary)

                Text(activeInfo.nextPrayer.remainingSuffix)
                    .font(.system(size: 12))
                    .foregroundColor(colors.subtleText)

                Text(activeInfo.remainingFormatted)
                    .font(.system(size: 34, weight: .heavy, design: .rounded))
                    .foregroundColor(colors.countdownColor)
            }
            .padding(.vertical, 16)
            .frame(maxWidth: .infinity, minHeight: 112, maxHeight: 148)
            .background(colors.activeCardBg)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(colors.activeCardBorder.opacity(0.5), lineWidth: 1)
            )
            .cornerRadius(12)

            VStack(spacing: 8) {
                ForEach(prayerTimes.asList, id: \.name) { item in
                    let isActive = (item.name == activeInfo.currentPrayer.rawValue)
                    HStack {
                        Circle()
                            .fill(isActive ? colors.activeCardBorder : colors.subtleText.opacity(0.35))
                            .frame(width: 8, height: 8)
                        Text(loc.localizedPrayerName(from: item.name))
                            .font(.system(size: 15, weight: isActive ? .bold : .medium))
                            .foregroundColor(isActive ? colors.activeCardBorder : colors.text)
                        Spacer()
                        Text(item.time)
                            .font(.system(size: 17, weight: .bold, design: .rounded))
                            .foregroundColor(isActive ? colors.activeTimeColor : colors.text)
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 10)
                    .frame(maxWidth: .infinity, minHeight: 46, maxHeight: .infinity)
                    .background(isActive ? colors.activeCardBg : colors.background)
                    .overlay(
                        RoundedRectangle(cornerRadius: 10)
                            .stroke(isActive ? colors.activeCardBorder : colors.cardBorder, lineWidth: isActive ? 1.6 : 1)
                    )
                    .cornerRadius(10)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    // MARK: - 4. Classic Mode (klasik)
    private var classicModeView: some View {
        VStack(spacing: 12) {
            HStack {
                Text(activeInfo.nextPrayer.remainingSuffix)
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(colors.subtleText)
                Spacer()
                Text(activeInfo.remainingFormatted)
                    .font(.system(size: 22, weight: .bold, design: .monospaced))
                    .foregroundColor(colors.countdownColor)
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 12)
            .frame(maxWidth: .infinity, minHeight: 54, maxHeight: 72)
            .background(colors.activeCardBg)
            .overlay(
                RoundedRectangle(cornerRadius: 8)
                    .stroke(colors.cardBorder, lineWidth: 1)
            )
            .cornerRadius(8)

            VStack(spacing: 0) {
                ForEach(Array(prayerTimes.asList.enumerated()), id: \.element.name) { idx, item in
                    let isActive = (item.name == activeInfo.currentPrayer.rawValue)
                    HStack {
                        Text(loc.localizedPrayerName(from: item.name))
                            .font(.system(size: 15, weight: isActive ? .bold : .regular))
                            .foregroundColor(isActive ? colors.activeCardBorder : colors.text)
                        Spacer()
                        Text(item.time)
                            .font(.system(size: 16, weight: .bold, design: .monospaced))
                            .foregroundColor(isActive ? colors.activeTimeColor : colors.text)
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 9)
                    .frame(maxWidth: .infinity, minHeight: 46, maxHeight: .infinity)
                    .background(isActive ? colors.activeCardBg : Color.clear)

                    if idx < prayerTimes.asList.count - 1 {
                        Divider().background(colors.cardBorder)
                    }
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(colors.background)
            .overlay(
                RoundedRectangle(cornerRadius: 8)
                    .stroke(colors.cardBorder, lineWidth: 1)
            )
            .cornerRadius(8)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}
