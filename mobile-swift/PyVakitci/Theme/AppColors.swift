import SwiftUI

public struct AppThemeColors {
    public let background: Color
    public let surface: Color
    public let primary: Color
    public let text: Color
    public let cardBorder: Color
    public let subtleText: Color
    public let activeCardBg: Color
    public let activeCardBorder: Color
    public let activeTimeColor: Color
    public let countdownColor: Color
    public let isDark: Bool
    public let themeKey: String

    // Dial Arc Colors matching desktop PrayerVisuals.py
    public static let arcImsak = Color(hex: 0xF97316)
    public static let arcGunes = Color(hex: 0x0EA5E9)
    public static let arcOgle = Color(hex: 0xEAB308)
    public static let arcIkindi = Color(hex: 0xF59E0B)
    public static let arcAksam = Color(hex: 0xA855F7)
    public static let arcYatsi = Color(hex: 0x3B82F6)
    public static let needleRed = Color(hex: 0xEF4444)

    public static let activeTimeLight = Color(hex: 0xDC2626)
    public static let activeTimeDark = Color(hex: 0xF87171)
    public static let countdownLight = Color(hex: 0xEA580C)
    public static let countdownDark = Color(hex: 0xFB923C)

    public static func forTheme(_ themeKey: String) -> AppThemeColors {
        switch themeKey.lowercased() {
        case "koyu":
            return AppThemeColors(
                background: Color(hex: 0x1E1E24),
                surface: Color(hex: 0x262630),
                primary: Color(hex: 0x3B82F6),
                text: Color(hex: 0xF3F4F6),
                cardBorder: Color(hex: 0x383846),
                subtleText: Color(hex: 0x9CA3AF),
                activeCardBg: Color(hex: 0x1E293B),
                activeCardBorder: Color(hex: 0x3B82F6),
                activeTimeColor: activeTimeDark,
                countdownColor: countdownDark,
                isDark: true,
                themeKey: "koyu"
            )
        case "gece_mavisi":
            return AppThemeColors(
                background: Color(hex: 0x0D1527),
                surface: Color(hex: 0x131E36),
                primary: Color(hex: 0x38BDF8),
                text: Color(hex: 0xF0F4F8),
                cardBorder: Color(hex: 0x23365C),
                subtleText: Color(hex: 0x94A3B8),
                activeCardBg: Color(hex: 0x192B4D),
                activeCardBorder: Color(hex: 0x38BDF8),
                activeTimeColor: activeTimeDark,
                countdownColor: countdownDark,
                isDark: true,
                themeKey: "gece_mavisi"
            )
        case "zumrut":
            return AppThemeColors(
                background: Color(hex: 0x0B1D17),
                surface: Color(hex: 0x102A21),
                primary: Color(hex: 0x10B981),
                text: Color(hex: 0xE6F4EA),
                cardBorder: Color(hex: 0x1C5240),
                subtleText: Color(hex: 0xA7D9C5),
                activeCardBg: Color(hex: 0x164435),
                activeCardBorder: Color(hex: 0x34D399),
                activeTimeColor: activeTimeDark,
                countdownColor: countdownDark,
                isDark: true,
                themeKey: "zumrut"
            )
        case "kehribar":
            return AppThemeColors(
                background: Color(hex: 0x211A16),
                surface: Color(hex: 0x2A211B),
                primary: Color(hex: 0xF59E0B),
                text: Color(hex: 0xFEF3C7),
                cardBorder: Color(hex: 0x4D3A2E),
                subtleText: Color(hex: 0xD4A373),
                activeCardBg: Color(hex: 0x3D2F24),
                activeCardBorder: Color(hex: 0xF59E0B),
                activeTimeColor: activeTimeDark,
                countdownColor: countdownDark,
                isDark: true,
                themeKey: "kehribar"
            )
        default:
            return AppThemeColors(
                background: Color(hex: 0xF8FAFC),
                surface: Color.white,
                primary: Color(hex: 0x2563EB),
                text: Color(hex: 0x0F172A),
                cardBorder: Color(hex: 0xDBE3EE),
                subtleText: Color(hex: 0x64748B),
                activeCardBg: Color(hex: 0xEFF6FF),
                activeCardBorder: Color(hex: 0x2563EB),
                activeTimeColor: activeTimeLight,
                countdownColor: countdownLight,
                isDark: false,
                themeKey: "varsayilan"
            )
        }
    }
}

public extension Color {
    init(hex: UInt32, alpha: Double = 1.0) {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(red: r, green: g, blue: b, opacity: alpha)
    }
}
