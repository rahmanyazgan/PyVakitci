import SwiftUI

public struct CustomTabBar: View {
    @ObservedObject private var loc = LocalizationManager.shared
    @Binding public var selectedTab: Int
    public let surfaceColor: Color
    public let primaryColor: Color
    public let textColor: Color
    public let borderColor: Color

    private static let tabAccents: [Color] = [
        Color(hex: 0x10B981), // Prayer Times (Emerald)
        Color(hex: 0x0EA5E9), // Weather (Sky Blue)
        Color(hex: 0xF59E0B), // Qibla (Amber)
        Color(hex: 0x8B5CF6), // Sounds (Purple)
        Color(hex: 0x3B82F6)  // Settings (Blue)
    ]

    public init(
        selectedTab: Binding<Int>,
        surfaceColor: Color,
        primaryColor: Color,
        textColor: Color,
        borderColor: Color = Color.gray.opacity(0.2)
    ) {
        self._selectedTab = selectedTab
        self.surfaceColor = surfaceColor
        self.primaryColor = primaryColor
        self.textColor = textColor
        self.borderColor = borderColor
    }

    public var body: some View {
        VStack(spacing: 0) {
            Rectangle()
                .fill(borderColor)
                .frame(height: 1)

            HStack(spacing: 0) {
                tabItem(index: 0, title: loc.tr("nav_vakit"), iconName: "clock.fill")
                tabItem(index: 1, title: loc.tr("nav_hava"), iconName: "cloud.sun.fill")
                tabItem(index: 2, title: loc.tr("nav_kible"), iconName: "safari.fill")
                tabItem(index: 3, title: loc.tr("nav_sesler"), iconName: "music.note")
                tabItem(index: 4, title: loc.tr("nav_ayarlar"), iconName: "gearshape.fill")
            }
            .padding(.horizontal, 8)
            .padding(.top, 8)
            .padding(.bottom, 6)
            .background(surfaceColor)
        }
    }

    private func tabItem(index: Int, title: String, iconName: String) -> some View {
        let isSelected = (selectedTab == index)
        let accent = Self.tabAccents[index % Self.tabAccents.count]

        return Button(action: {
            selectedTab = index
        }) {
            VStack(spacing: 4) {
                Image(systemName: iconName)
                    .font(.system(size: 18, weight: isSelected ? .bold : .regular))
                    .foregroundColor(isSelected ? .white : textColor.opacity(0.5))
                    .frame(width: 34, height: 28)
                    .background(
                        RoundedRectangle(cornerRadius: 8)
                            .fill(isSelected ? accent : Color.clear)
                    )

                Text(title)
                    .font(.system(size: 10, weight: isSelected ? .bold : .medium))
                    .foregroundColor(isSelected ? accent : textColor.opacity(0.55))
                    .lineLimit(1)
            }
            .frame(maxWidth: .infinity)
        }
    }
}
