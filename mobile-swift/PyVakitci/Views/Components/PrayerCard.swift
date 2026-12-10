import SwiftUI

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
                        isActive: item.name == activePrayer.rawValue,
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
                        isActive: item.name == activePrayer.rawValue,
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

    public var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(LocalizationManager.shared.localizedPrayerName(from: title))
                .font(.system(size: 12, weight: isActive ? .bold : .medium))
                .foregroundColor(isActive ? colors.activeCardBorder : colors.subtleText)
                .lineLimit(1)
                .frame(maxWidth: .infinity, alignment: .leading)

            Text(time)
                .font(.system(size: 16, weight: .bold, design: .rounded))
                .foregroundColor(isActive ? colors.activeTimeColor : colors.text)
                .frame(maxWidth: .infinity, alignment: .trailing)
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 10)
        .frame(maxWidth: .infinity, maxHeight: expand ? .infinity : nil)
        .background(isActive ? colors.activeCardBg : colors.surface)
        .cornerRadius(10)
        .overlay(
            RoundedRectangle(cornerRadius: 10)
                .stroke(isActive ? colors.activeCardBorder : colors.cardBorder, lineWidth: isActive ? 1.8 : 1.0)
        )
    }
}
