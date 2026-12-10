import SwiftUI

public struct CustomTabBar: View {
    @ObservedObject private var loc = LocalizationManager.shared
    @AppStorage("selected_theme") private var currentTheme: String = "varsayilan"
    @Binding public var selectedTab: Int
    public let surfaceColor: Color
    public let primaryColor: Color
    public let textColor: Color
    public let borderColor: Color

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
        let themeColors = AppThemeColors.forTheme(currentTheme)
        let barBg = themeColors.isDark ? themeColors.background : Color(hex: 0xE5E7EB)
        let selectedBg = themeColors.isDark ? themeColors.activeCardBg : Color.white

        let items: [(index: Int, title: String)] = [
            (0, loc.tr("nav_vakit")),
            (1, loc.tr("nav_hava")),
            (2, loc.tr("nav_kible")),
            (3, loc.tr("nav_sesler")),
            (4, loc.tr("nav_ayarlar"))
        ]

        HStack(spacing: 0) {
            ForEach(items, id: \.index) { item in
                tabItem(
                    index: item.index,
                    title: item.title,
                    isLast: item.index == items.count - 1,
                    selectedBg: selectedBg
                )
            }
        }
        .frame(height: 56)
        .background(barBg.ignoresSafeArea(edges: .bottom))
    }

    private func tabItem(index: Int, title: String, isLast: Bool, selectedBg: Color) -> some View {
        let isSelected = (selectedTab == index)
        let adjacentSelected = isSelected || (selectedTab == index + 1)

        return Button(action: {
            selectedTab = index
        }) {
            ZStack {
                tabIcon(for: index)
                    .frame(width: 38, height: 38)
                    .opacity(isSelected ? 1.0 : 0.72)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(isSelected ? selectedBg : Color.clear)
            .overlay(
                Rectangle()
                    .fill(isSelected ? primaryColor : borderColor)
                    .frame(height: isSelected ? 3 : 1),
                alignment: .top
            )
            .overlay(
                Group {
                    if !isLast {
                        Rectangle()
                            .fill(borderColor.opacity(adjacentSelected ? 0.9 : 0.45))
                            .frame(width: 1)
                    }
                },
                alignment: .trailing
            )
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(title)
        .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : [.isButton])
    }

    @ViewBuilder
    private func tabIcon(for index: Int) -> some View {
        switch index {
        case 0:
            Image("ic_tab_vakit")
                .resizable()
                .interpolation(.high)
                .scaledToFit()
        case 1:
            WeatherTabIcon()
        case 2:
            QiblaTabIcon()
        case 3:
            Image("ic_tab_sesler")
                .resizable()
                .interpolation(.high)
                .scaledToFit()
        default:
            Image("ic_tab_ayarlar")
                .resizable()
                .interpolation(.high)
                .scaledToFit()
        }
    }
}

/// Sky-blue rounded square with yellow sun and white cloud matching desktop/Android icon family.
private struct WeatherTabIcon: View {
    var body: some View {
        Canvas { context, size in
            let u = min(size.width, size.height) / 64.0
            let bgRect = CGRect(x: 4 * u, y: 4 * u, width: 56 * u, height: 56 * u)
            let bgPath = Path(roundedRect: bgRect, cornerRadius: 14 * u)
            context.fill(
                bgPath,
                with: .linearGradient(
                    Gradient(colors: [Color(hex: 0x38BDF8), Color(hex: 0x0284C7)]),
                    startPoint: CGPoint(x: 32 * u, y: 4 * u),
                    endPoint: CGPoint(x: 32 * u, y: 60 * u)
                )
            )

            let sunCenter = CGPoint(x: 24 * u, y: 24 * u)
            let sunR = 11 * u
            let sunPath = Path(ellipseIn: CGRect(x: sunCenter.x - sunR, y: sunCenter.y - sunR, width: sunR * 2, height: sunR * 2))
            context.fill(
                sunPath,
                with: .radialGradient(
                    Gradient(colors: [Color(hex: 0xFEF08A), Color(hex: 0xFACC15), Color(hex: 0xEAB308)]),
                    center: sunCenter,
                    startRadius: 0,
                    endRadius: 14 * u
                )
            )

            let cloudBase = Path(roundedRect: CGRect(x: 16 * u, y: 31 * u, width: 34 * u, height: 15 * u), cornerRadius: 7.5 * u)
            context.fill(cloudBase, with: .color(.white))

            let puffLeft = Path(ellipseIn: CGRect(x: 17 * u, y: 20 * u, width: 18 * u, height: 18 * u))
            context.fill(puffLeft, with: .color(.white))

            let puffRight = Path(ellipseIn: CGRect(x: 27 * u, y: 17 * u, width: 20 * u, height: 20 * u))
            context.fill(puffRight, with: .color(.white))
        }
    }
}

/// Warm orange rounded square with crisp white compass dial and directional needle matching desktop/Android icon family.
private struct QiblaTabIcon: View {
    var body: some View {
        Canvas { context, size in
            let u = min(size.width, size.height) / 64.0
            let bgRect = CGRect(x: 4 * u, y: 4 * u, width: 56 * u, height: 56 * u)
            let bgPath = Path(roundedRect: bgRect, cornerRadius: 14 * u)
            context.fill(
                bgPath,
                with: .linearGradient(
                    Gradient(colors: [Color(hex: 0xFB923C), Color(hex: 0xEA580C)]),
                    startPoint: CGPoint(x: 32 * u, y: 4 * u),
                    endPoint: CGPoint(x: 32 * u, y: 60 * u)
                )
            )

            let c = CGPoint(x: 32 * u, y: 32 * u)
            let ringR = 17.5 * u
            let ringPath = Path(ellipseIn: CGRect(x: c.x - ringR, y: c.y - ringR, width: ringR * 2, height: ringR * 2))
            context.stroke(ringPath, with: .color(.white), lineWidth: 3 * u)

            let northNeedle = Path { p in
                p.move(to: CGPoint(x: 42.5 * u, y: 21.5 * u))
                p.addLine(to: CGPoint(x: 35.5 * u, y: 35.5 * u))
                p.addLine(to: CGPoint(x: 28.5 * u, y: 28.5 * u))
                p.closeSubpath()
            }
            let southNeedle = Path { p in
                p.move(to: CGPoint(x: 21.5 * u, y: 42.5 * u))
                p.addLine(to: CGPoint(x: 35.5 * u, y: 35.5 * u))
                p.addLine(to: CGPoint(x: 28.5 * u, y: 28.5 * u))
                p.closeSubpath()
            }
            context.fill(northNeedle, with: .color(Color(hex: 0xFEF08A)))
            context.fill(southNeedle, with: .color(.white))

            let pinR = 2.4 * u
            let pinPath = Path(ellipseIn: CGRect(x: c.x - pinR, y: c.y - pinR, width: pinR * 2, height: pinR * 2))
            context.fill(pinPath, with: .color(Color(hex: 0xEA580C)))
        }
    }
}
