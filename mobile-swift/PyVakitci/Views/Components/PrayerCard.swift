import SwiftUI

internal func isMatchingPrayer(_ cardName: String, _ prayer: PrayerKind) -> Bool {
    if cardName.caseInsensitiveCompare(prayer.rawValue) == .orderedSame { return true }
    if prayer == .imsak && (cardName.caseInsensitiveCompare("İmsak") == .orderedSame || cardName.caseInsensitiveCompare("Sabah") == .orderedSame) {
        return true
    }
    return false
}

public struct PrayerGrid: View {
    public let times: [(name: String, time: String)]
    public let activePrayer: PrayerKind
    public let colors: AppThemeColors
    public let expandCards: Bool

    public init(times: [(name: String, time: String)], activePrayer: PrayerKind, colors: AppThemeColors, expandCards: Bool = false) {
        self.times = times
        self.activePrayer = activePrayer
        self.colors = colors
        self.expandCards = expandCards
    }

    public var body: some View {
        VStack(spacing: 8) {
            // Row 1: Fajr, Sunrise, Dhuhr
            HStack(spacing: 8) {
                ForEach(times.prefix(3), id: \.name) { item in
                    PrayerCard(
                        title: item.name,
                        time: item.time,
                        isActive: isMatchingPrayer(item.name, activePrayer),
                        colors: colors,
                        expand: expandCards
                    )
                }
            }
            .frame(maxWidth: .infinity, maxHeight: expandCards ? .infinity : nil)

            // Row 2: Asr, Maghrib, Isha
            HStack(spacing: 8) {
                ForEach(times.suffix(3), id: \.name) { item in
                    PrayerCard(
                        title: item.name,
                        time: item.time,
                        isActive: isMatchingPrayer(item.name, activePrayer),
                        colors: colors,
                        expand: expandCards
                    )
                }
            }
            .frame(maxWidth: .infinity, maxHeight: expandCards ? .infinity : nil)
        }
    }
}

public struct PrayerCard: View {
    public let title: String
    public let time: String
    public let isActive: Bool
    public let colors: AppThemeColors
    public let expand: Bool

    public init(title: String, time: String, isActive: Bool, colors: AppThemeColors, expand: Bool = false) {
        self.title = title
        self.time = time
        self.isActive = isActive
        self.colors = colors
        self.expand = expand
    }

    private var cardBackground: Color {
        if isActive { return colors.activeCardBg }
        return colors.isDark ? colors.surface : Color(hex: 0xF8FAFC)
    }

    public var body: some View {
        Group {
            if expand {
                GeometryReader { geo in
                    let cardScale = min(1.85, max(0.95, min(geo.size.width / 100.0, geo.size.height / 62.0)))
                    cardContent(scale: cardScale, stretch: true)
                }
            } else {
                cardContent(scale: 1.0, stretch: false)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: expand ? .infinity : nil)
        .background(cardBackground)
        .cornerRadius(10)
        .overlay(
            RoundedRectangle(cornerRadius: 10)
                .stroke(isActive ? colors.activeCardBorder : colors.cardBorder, lineWidth: isActive ? 1.8 : 1.0)
        )
    }

    private func cardContent(scale: CGFloat, stretch: Bool) -> some View {
        VStack(alignment: .leading, spacing: 4 * scale) {
            Text(LocalizationManager.shared.localizedPrayerName(from: title))
                .font(.system(size: 14.5 * scale, weight: isActive ? .bold : .medium))
                .foregroundColor(isActive ? colors.activeCardBorder : colors.subtleText)
                .lineLimit(1)
                .minimumScaleFactor(0.72)
                .frame(maxWidth: .infinity, alignment: .leading)

            if stretch {
                Spacer(minLength: 2)
            }

            Text(time)
                .font(.system(size: 21.0 * scale, weight: .bold, design: .rounded))
                .foregroundColor(isActive ? colors.activeTimeColor : colors.text)
                .lineLimit(1)
                .minimumScaleFactor(0.72)
                .frame(maxWidth: .infinity, alignment: .trailing)
        }
        .padding(.horizontal, 11.0 * scale)
        .padding(.vertical, 9.0 * scale)
        .frame(maxWidth: .infinity, maxHeight: stretch ? .infinity : nil, alignment: .topLeading)
    }
}
